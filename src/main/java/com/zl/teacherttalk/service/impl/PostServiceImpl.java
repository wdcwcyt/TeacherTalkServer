package com.zl.teacherttalk.service.impl;

import com.zl.teacherttalk.common.BusinessException;
import com.zl.teacherttalk.common.ErrorCode;
import com.zl.teacherttalk.common.PageResult;
import com.zl.teacherttalk.dto.CommentCreateRequest;
import com.zl.teacherttalk.dto.FavoriteStateResponse;
import com.zl.teacherttalk.dto.LikeStateResponse;
import com.zl.teacherttalk.dto.PostCreateRequest;
import com.zl.teacherttalk.dto.PostCommentResponse;
import com.zl.teacherttalk.dto.PostDetailResponse;
import com.zl.teacherttalk.dto.PostDetailRow;
import com.zl.teacherttalk.dto.PostListRow;
import com.zl.teacherttalk.dto.PostListItemResponse;
import com.zl.teacherttalk.dto.PostResponse;
import com.zl.teacherttalk.dto.PostThumbnailRow;
import com.zl.teacherttalk.dto.PostUpdateRequest;
import com.zl.teacherttalk.entity.Post;
import com.zl.teacherttalk.entity.PostComment;
import com.zl.teacherttalk.entity.PostImage;
import com.zl.teacherttalk.mapper.PostCommentMapper;
import com.zl.teacherttalk.mapper.PostFavoriteMapper;
import com.zl.teacherttalk.mapper.PostImageMapper;
import com.zl.teacherttalk.mapper.PostLikeMapper;
import com.zl.teacherttalk.mapper.PostMapper;
import com.zl.teacherttalk.security.CurrentUserContext;
import com.zl.teacherttalk.service.FileStorageService;
import com.zl.teacherttalk.service.PostService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PostServiceImpl implements PostService {

    private static final Logger log = LoggerFactory.getLogger(PostServiceImpl.class);

    private final PostMapper postMapper;
    private final PostImageMapper postImageMapper;
    private final PostLikeMapper postLikeMapper;
    private final PostFavoriteMapper postFavoriteMapper;
    private final PostCommentMapper postCommentMapper;
    private final FileStorageService fileStorageService;

    public PostServiceImpl(
            PostMapper postMapper,
            PostImageMapper postImageMapper,
            PostLikeMapper postLikeMapper,
            PostFavoriteMapper postFavoriteMapper,
            PostCommentMapper postCommentMapper,
            FileStorageService fileStorageService
    ) {
        this.postMapper = postMapper;
        this.postImageMapper = postImageMapper;
        this.postLikeMapper = postLikeMapper;
        this.postFavoriteMapper = postFavoriteMapper;
        this.postCommentMapper = postCommentMapper;
        this.fileStorageService = fileStorageService;
    }

    @Override
    public PageResult<PostListItemResponse> listPosts(int page, int size) {
        Long userId = requireExistingUserId();
        long offset = (long) (page - 1) * size;
        long total = postMapper.countPosts();
        List<PostListRow> rows = postMapper.selectPostPage(offset, size, userId);
        return toPostPage(rows, page, size, total);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<PostListItemResponse> listMyPosts(int page, int size) {
        Long userId = requireExistingUserId();
        long offset = (long) (page - 1) * size;
        long total = postMapper.countPostsByUserId(userId);
        List<PostListRow> rows = postMapper.selectMyPostPage(offset, size, userId);
        return toPostPage(rows, page, size, total);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<PostListItemResponse> listFavoritePosts(int page, int size) {
        Long userId = requireExistingUserId();
        long offset = (long) (page - 1) * size;
        long total = postMapper.countFavoritePosts(userId);
        List<PostListRow> rows = postMapper.selectFavoritePostPage(offset, size, userId);
        return toPostPage(rows, page, size, total);
    }

    private PageResult<PostListItemResponse> toPostPage(
            List<PostListRow> rows,
            int page,
            int size,
            long total
    ) {
        Map<Long, List<String>> thumbnailsByPostId = loadThumbnails(rows);
        List<PostListItemResponse> posts = rows.stream()
                .map(row -> PostListItemResponse.from(
                        row,
                        thumbnailsByPostId.getOrDefault(row.getId(), List.of())
                ))
                .toList();
        return PageResult.of(posts, page, size, total);
    }

    @Override
    @Transactional
    public PostResponse createPost(PostCreateRequest request) {
        Long userId = requireExistingUserId();
        List<String> imageUrls = normalizeAndValidateImageUrls(request.imageUrls());
        LocalDateTime now = LocalDateTime.now();
        Post post = new Post();
        post.setUserId(userId);
        post.setTitle(request.title());
        post.setContent(request.content());
        post.setLikeCount(0);
        post.setFavoriteCount(0);
        post.setCommentCount(0);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);

        int affectedRows = postMapper.insert(post);
        if (affectedRows != 1 || post.getId() == null) {
            throw new IllegalStateException("帖子写入失败");
        }

        savePostImages(post.getId(), imageUrls, now);

        log.info(
                "帖子发布成功: postId={}, userId={}, imageCount={}",
                post.getId(),
                userId,
                imageUrls.size()
        );
        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                imageUrls,
                post.getUserId(),
                post.getLikeCount(),
                post.getFavoriteCount(),
                post.getCommentCount(),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PostDetailResponse getPost(Long postId) {
        Long userId = requireExistingUserId();
        PostDetailRow row = postMapper.selectPostDetail(postId, userId);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "帖子不存在");
        }

        List<String> imageUrls = postMapper.selectPostImageUrls(postId);
        return PostDetailResponse.from(row, imageUrls);
    }

    @Override
    @Transactional
    public PostResponse updatePost(Long postId, PostUpdateRequest request) {
        Long userId = requireExistingUserId();
        Post existingPost = postMapper.selectById(postId);
        if (existingPost == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "帖子不存在");
        }
        if (!userId.equals(existingPost.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能编辑自己的帖子");
        }

        List<String> imageUrls = normalizeAndValidateImageUrls(request.imageUrls());
        LocalDateTime now = LocalDateTime.now();
        requireOneAffectedRow(
                postMapper.updatePostContent(
                        postId,
                        userId,
                        request.title(),
                        request.content(),
                        now
                ),
                "帖子更新失败"
        );
        postMapper.deletePostImages(postId);
        savePostImages(postId, imageUrls, now);

        Post updatedPost = postMapper.selectById(postId);
        if (updatedPost == null) {
            throw new IllegalStateException("更新后的帖子不存在");
        }
        log.info("帖子编辑成功: postId={}, userId={}, imageCount={}", postId, userId, imageUrls.size());
        return new PostResponse(
                updatedPost.getId(),
                updatedPost.getTitle(),
                updatedPost.getContent(),
                imageUrls,
                updatedPost.getUserId(),
                updatedPost.getLikeCount(),
                updatedPost.getFavoriteCount(),
                updatedPost.getCommentCount(),
                updatedPost.getCreatedAt(),
                updatedPost.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    public LikeStateResponse likePost(Long postId) {
        Long userId = requireExistingUserId();
        requireExistingPost(postId);

        int insertedRows = postLikeMapper.insertIgnore(postId, userId, LocalDateTime.now());
        if (insertedRows == 1) {
            requireOneAffectedRow(postMapper.incrementLikeCount(postId), "点赞计数更新失败");
            log.info("帖子点赞成功: postId={}, userId={}", postId, userId);
        }
        return new LikeStateResponse(true, postMapper.selectLikeCountForUpdate(postId));
    }

    @Override
    @Transactional
    public LikeStateResponse unlikePost(Long postId) {
        Long userId = requireExistingUserId();
        requireExistingPost(postId);

        int deletedRows = postLikeMapper.delete(postId, userId);
        if (deletedRows == 1) {
            postMapper.decrementLikeCount(postId);
            log.info("帖子取消点赞成功: postId={}, userId={}", postId, userId);
        }
        return new LikeStateResponse(false, postMapper.selectLikeCountForUpdate(postId));
    }

    @Override
    @Transactional
    public FavoriteStateResponse favoritePost(Long postId) {
        Long userId = requireExistingUserId();
        requireExistingPost(postId);

        int insertedRows = postFavoriteMapper.insertIgnore(postId, userId, LocalDateTime.now());
        if (insertedRows == 1) {
            requireOneAffectedRow(postMapper.incrementFavoriteCount(postId), "收藏计数更新失败");
            log.info("帖子收藏成功: postId={}, userId={}", postId, userId);
        }
        return new FavoriteStateResponse(true, postMapper.selectFavoriteCountForUpdate(postId));
    }

    @Override
    @Transactional
    public FavoriteStateResponse unfavoritePost(Long postId) {
        Long userId = requireExistingUserId();
        requireExistingPost(postId);

        int deletedRows = postFavoriteMapper.delete(postId, userId);
        if (deletedRows == 1) {
            postMapper.decrementFavoriteCount(postId);
            log.info("帖子取消收藏成功: postId={}, userId={}", postId, userId);
        }
        return new FavoriteStateResponse(false, postMapper.selectFavoriteCountForUpdate(postId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<PostCommentResponse> listPostComments(Long postId, int page, int size) {
        requireExistingUserId();
        requireExistingPost(postId);

        long offset = (long) (page - 1) * size;
        long total = postCommentMapper.countByPostId(postId);
        List<PostCommentResponse> comments = postCommentMapper.selectCommentPage(
                postId,
                offset,
                size
        );
        return PageResult.of(comments, page, size, total);
    }

    @Override
    @Transactional
    public PostCommentResponse createPostComment(Long postId, CommentCreateRequest request) {
        Long userId = requireExistingUserId();
        requireExistingPost(postId);
        String content = normalizeCommentContent(request.content());
        LocalDateTime now = LocalDateTime.now();

        PostComment comment = new PostComment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setCreatedAt(now);
        comment.setUpdatedAt(now);
        if (postCommentMapper.insert(comment) != 1 || comment.getId() == null) {
            throw new IllegalStateException("评论写入失败");
        }

        requireOneAffectedRow(postMapper.incrementCommentCount(postId), "评论计数更新失败");
        PostCommentResponse response = postCommentMapper.selectCommentById(comment.getId());
        if (response == null) {
            throw new IllegalStateException("评论读取失败");
        }

        log.info("帖子评论成功: postId={}, commentId={}, userId={}", postId, comment.getId(), userId);
        return response;
    }

    private Long requireExistingUserId() {
        Long userId = CurrentUserContext.requireUserId();
        if (!postMapper.userExists(userId)) {
            log.warn("当前用户不存在: userId={}", userId);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    private void requireExistingPost(Long postId) {
        if (!postMapper.postExists(postId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "帖子不存在");
        }
    }

    private void requireOneAffectedRow(int affectedRows, String message) {
        if (affectedRows != 1) {
            throw new IllegalStateException(message);
        }
    }

    private String normalizeCommentContent(String content) {
        String normalizedContent = content == null ? "" : content.strip();
        if (normalizedContent.isEmpty() || normalizedContent.length() > 500) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评论内容必须为 1～500 个字符");
        }
        return normalizedContent;
    }

    private Map<Long, List<String>> loadThumbnails(List<PostListRow> rows) {
        if (rows.isEmpty()) {
            return Map.of();
        }

        List<Long> postIds = rows.stream()
                .map(PostListRow::getId)
                .toList();
        Map<Long, List<String>> thumbnailsByPostId = new HashMap<>();
        for (PostThumbnailRow image : postMapper.selectPostThumbnails(postIds)) {
            String thumbnailUrl = toThumbnailUrl(image.getUrl());
            thumbnailsByPostId
                    .computeIfAbsent(image.getPostId(), ignored -> new ArrayList<>())
                    .add(thumbnailUrl);
        }
        return thumbnailsByPostId;
    }

    private String toThumbnailUrl(String originalUrl) {
        int slashIndex = originalUrl.lastIndexOf('/');
        int dotIndex = originalUrl.lastIndexOf('.');
        if (dotIndex <= slashIndex) {
            return originalUrl + "_thumb.jpg";
        }
        return originalUrl.substring(0, dotIndex) + "_thumb.jpg";
    }

    private void savePostImages(Long postId, List<String> imageUrls, LocalDateTime now) {
        for (int index = 0; index < imageUrls.size(); index++) {
            PostImage postImage = new PostImage();
            postImage.setPostId(postId);
            postImage.setUrl(imageUrls.get(index));
            postImage.setSortOrder(index);
            postImage.setCreatedAt(now);
            postImage.setUpdatedAt(now);
            if (postImageMapper.insert(postImage) != 1) {
                throw new IllegalStateException("帖子图片写入失败");
            }
        }
    }

    private List<String> normalizeAndValidateImageUrls(List<String> imageUrls) {
        if (imageUrls.size() > 5) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "最多上传 5 张图片");
        }

        List<String> normalizedUrls = new ArrayList<>(imageUrls.size());
        Set<String> uniqueUrls = new HashSet<>();
        for (String rawImageUrl : imageUrls) {
            if (rawImageUrl == null || rawImageUrl.isBlank()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "图片地址不能为空");
            }
            String imageUrl = rawImageUrl.strip();
            if (!fileStorageService.isOriginalImageAvailable(imageUrl)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "图片地址无效");
            }
            if (!uniqueUrls.add(imageUrl)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "图片不能重复");
            }
            normalizedUrls.add(imageUrl);
        }
        return normalizedUrls;
    }
}
