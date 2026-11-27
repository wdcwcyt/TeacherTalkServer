package com.zl.teacherttalk.controller;

import com.zl.teacherttalk.common.PageResult;
import com.zl.teacherttalk.common.Result;
import com.zl.teacherttalk.dto.CommentCreateRequest;
import com.zl.teacherttalk.dto.FavoriteStateResponse;
import com.zl.teacherttalk.dto.LikeStateResponse;
import com.zl.teacherttalk.dto.PostCreateRequest;
import com.zl.teacherttalk.dto.PostCommentResponse;
import com.zl.teacherttalk.dto.PostDetailResponse;
import com.zl.teacherttalk.dto.PostListItemResponse;
import com.zl.teacherttalk.dto.PostResponse;
import com.zl.teacherttalk.dto.PostUpdateRequest;
import com.zl.teacherttalk.service.PostService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping
    public Result<PageResult<PostListItemResponse>> listPosts(
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "必须从 1 开始")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "不能小于 1")
            @Max(value = 50, message = "不能超过 50")
            int size
    ) {
        return Result.success(postService.listPosts(page, size));
    }

    @PostMapping
    public Result<PostResponse> createPost(@Valid @RequestBody PostCreateRequest request) {
        return Result.success(postService.createPost(request));
    }

    @GetMapping("/mine")
    public Result<PageResult<PostListItemResponse>> listMyPosts(
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "必须从 1 开始")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "不能小于 1")
            @Max(value = 50, message = "不能超过 50")
            int size
    ) {
        return Result.success(postService.listMyPosts(page, size));
    }

    @GetMapping("/favorites")
    public Result<PageResult<PostListItemResponse>> listFavoritePosts(
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "必须从 1 开始")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "不能小于 1")
            @Max(value = 50, message = "不能超过 50")
            int size
    ) {
        return Result.success(postService.listFavoritePosts(page, size));
    }

    @GetMapping("/{id}")
    public Result<PostDetailResponse> getPost(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(postService.getPost(id));
    }

    @PutMapping("/{id}")
    public Result<PostResponse> updatePost(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id,
            @Valid @RequestBody PostUpdateRequest request
    ) {
        return Result.success(postService.updatePost(id, request));
    }

    @PostMapping("/{id}/like")
    public Result<LikeStateResponse> likePost(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(postService.likePost(id));
    }

    @DeleteMapping("/{id}/like")
    public Result<LikeStateResponse> unlikePost(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(postService.unlikePost(id));
    }

    @PostMapping("/{id}/favorite")
    public Result<FavoriteStateResponse> favoritePost(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(postService.favoritePost(id));
    }

    @DeleteMapping("/{id}/favorite")
    public Result<FavoriteStateResponse> unfavoritePost(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(postService.unfavoritePost(id));
    }

    @GetMapping("/{id}/comments")
    public Result<PageResult<PostCommentResponse>> listPostComments(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id,
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "必须从 1 开始")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "不能小于 1")
            @Max(value = 50, message = "不能超过 50")
            int size
    ) {
        return Result.success(postService.listPostComments(id, page, size));
    }

    @PostMapping("/{id}/comments")
    public Result<PostCommentResponse> createPostComment(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id,
            @Valid @RequestBody CommentCreateRequest request
    ) {
        return Result.success(postService.createPostComment(id, request));
    }
}
