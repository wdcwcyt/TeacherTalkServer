package com.zl.teacherttalk.service;

import com.zl.teacherttalk.common.PageResult;
import com.zl.teacherttalk.dto.CommentCreateRequest;
import com.zl.teacherttalk.dto.FavoriteStateResponse;
import com.zl.teacherttalk.dto.LikeStateResponse;
import com.zl.teacherttalk.dto.PostCreateRequest;
import com.zl.teacherttalk.dto.PostCommentResponse;
import com.zl.teacherttalk.dto.PostDetailResponse;
import com.zl.teacherttalk.dto.PostListItemResponse;
import com.zl.teacherttalk.dto.PostResponse;
import com.zl.teacherttalk.dto.PostUpdateRequest;

public interface PostService {

    PageResult<PostListItemResponse> listPosts(int page, int size);

    PageResult<PostListItemResponse> listMyPosts(int page, int size);

    PageResult<PostListItemResponse> listFavoritePosts(int page, int size);

    PostResponse createPost(PostCreateRequest request);

    PostDetailResponse getPost(Long postId);

    PostResponse updatePost(Long postId, PostUpdateRequest request);

    LikeStateResponse likePost(Long postId);

    LikeStateResponse unlikePost(Long postId);

    FavoriteStateResponse favoritePost(Long postId);

    FavoriteStateResponse unfavoritePost(Long postId);

    PageResult<PostCommentResponse> listPostComments(Long postId, int page, int size);

    PostCommentResponse createPostComment(Long postId, CommentCreateRequest request);
}
