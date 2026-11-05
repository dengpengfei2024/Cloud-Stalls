package com.cloudstalls.marketing.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.marketing.dto.PostCreateRequest;
import com.cloudstalls.marketing.dto.PostVO;
import com.cloudstalls.marketing.entity.Post;
import com.cloudstalls.marketing.entity.PostLike;
import com.cloudstalls.marketing.mapper.PostLikeMapper;
import com.cloudstalls.marketing.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 打卡笔记：先审后发；点赞用唯一键防重
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {

    private final PostMapper postMapper;
    private final PostLikeMapper postLikeMapper;
    private final StallClient stallClient;

    public PageResult<PostVO> feed(PageQuery query, Long marketId, Long stallId) {
        Page<Post> page = postMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Post>lambdaQuery()
                        .eq(Post::getStatus, 1)
                        .eq(marketId != null, Post::getMarketId, marketId)
                        .eq(stallId != null, Post::getStallId, stallId)
                        .orderByDesc(Post::getCreateTime));
        return toPageResult(page);
    }

    public PageResult<PostVO> myPosts(Long userId, PageQuery query) {
        Page<Post> page = postMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Post>lambdaQuery()
                        .eq(Post::getUserId, userId)
                        .orderByDesc(Post::getCreateTime));
        return toPageResult(page);
    }

    public PageResult<PostVO> adminPage(PageQuery query, Integer status) {
        Page<Post> page = postMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Post>lambdaQuery()
                        .eq(status != null, Post::getStatus, status)
                        .orderByDesc(Post::getCreateTime));
        return toPageResult(page);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long publish(Long userId, PostCreateRequest request) {
        Post post = new Post();
        post.setUserId(userId);
        post.setMarketId(request.getMarketId());
        post.setStallId(request.getStallId());
        post.setContent(request.getContent());
        post.setImages(request.getImages() == null ? null : JSONUtil.toJsonStr(request.getImages()));
        post.setLikeCount(0);
        post.setStatus(0);
        postMapper.insert(post);
        return post.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void audit(Long postId, Integer status) {
        if (status == null || (status != 1 && status != 2)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "审核结果只能是 1 或 2");
        }
        Post post = require(postId);
        post.setStatus(status);
        postMapper.updateById(post);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean like(Long userId, Long postId) {
        requirePublished(postId);
        int inserted = postLikeMapper.insertIgnore(postId, userId);
        if (inserted > 0) {
            postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                    .eq(Post::getId, postId)
                    .setSql("like_count = like_count + 1"));
        }
        return inserted > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean unlike(Long userId, Long postId) {
        int deleted = postLikeMapper.deleteLike(postId, userId);
        if (deleted > 0) {
            postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                    .eq(Post::getId, postId)
                    .setSql("like_count = GREATEST(0, like_count - 1)"));
        }
        return deleted > 0;
    }

    public Post require(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "笔记不存在");
        }
        return post;
    }

    private void requirePublished(Long postId) {
        Post post = require(postId);
        if (post.getStatus() == null || post.getStatus() != 1) {
            throw new BizException(ErrorCode.NOT_FOUND, "笔记不存在或未发布");
        }
    }

    private PageResult<PostVO> toPageResult(Page<Post> page) {
        List<Post> posts = page.getRecords();
        Long currentUserId = com.cloudstalls.common.context.UserContext.getUserId();
        Set<Long> likedIds = Set.of();
        if (currentUserId != null && !posts.isEmpty()) {
            List<PostLike> likes = postLikeMapper.selectList(Wrappers.<PostLike>lambdaQuery()
                    .eq(PostLike::getUserId, currentUserId)
                    .in(PostLike::getPostId, posts.stream().map(Post::getId).toList()));
            likedIds = likes.stream().map(PostLike::getPostId).collect(Collectors.toSet());
        }
        List<PostVO> list = new ArrayList<>();
        for (Post post : posts) {
            PostVO vo = new PostVO();
            vo.setId(post.getId());
            vo.setUserId(post.getUserId());
            vo.setMarketId(post.getMarketId());
            vo.setStallId(post.getStallId());
            vo.setContent(post.getContent());
            vo.setLikeCount(post.getLikeCount());
            vo.setLiked(likedIds.contains(post.getId()));
            vo.setStatus(post.getStatus());
            vo.setCreateTime(post.getCreateTime());
            if (StringUtils.hasText(post.getImages())) {
                try {
                    vo.setImages(JSONUtil.toList(post.getImages(), String.class));
                } catch (Exception ignored) {
                    vo.setImages(new ArrayList<>());
                }
            }
            if (post.getStallId() != null) {
                vo.setStallName(stallNameQuietly(post.getStallId()));
            }
            list.add(vo);
        }
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private String stallNameQuietly(Long stallId) {
        try {
            StallDTO stall = FeignResults.require(stallClient.getStall(stallId));
            return stall == null ? null : stall.getName();
        } catch (Exception e) {
            return null;
        }
    }
}