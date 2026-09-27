package com.cloudstalls.user.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.user.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "通用")
@RestController
@RequestMapping("/api/v1/common")
@RequiredArgsConstructor
public class CommonController {

    private final FileStorageService fileStorageService;

    @Operation(summary = "上传图片，返回可访问 URL")
    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.store(file);
        Map<String, String> data = new LinkedHashMap<>();
        data.put("url", url);
        data.put("name", file.getOriginalFilename());
        return Result.ok(data);
    }

    @Operation(summary = "字典查询：前端下拉框统一走这里，避免枚举散落")
    @GetMapping("/dict/{type}")
    public Result<List<Map<String, Object>>> dict(@PathVariable String type) {
        return Result.ok(switch (type) {
            case "order-status" -> List.of(
                    item(0, "待支付"), item(1, "已支付"), item(2, "已接单"), item(3, "制作中"),
                    item(4, "待取餐"), item(5, "已完成"), item(6, "已取消"), item(7, "退款中"), item(8, "已退款"));
            case "stall-status" -> List.of(
                    item(0, "待审核"), item(1, "营业"), item(2, "停业"), item(3, "关闭"));
            case "attendance-status" -> List.of(
                    item(1, "出摊"), item(0, "未出摊"), item(2, "请假"));
            case "subscription-type" -> List.of(
                    item(1, "展示版"), item(2, "经营版"));
            case "user-type" -> List.of(
                    item(1, "平台管理"), item(2, "运营方管理"), item(3, "摊主"), item(4, "消费者"));
            case "cert-status" -> List.of(
                    item(0, "待核验"), item(1, "有效"), item(2, "即将到期"), item(3, "已过期"));
            case "post-status" -> List.of(
                    item(0, "待审"), item(1, "发布"), item(2, "屏蔽"));
            default -> List.of();
        });
    }

    private Map<String, Object> item(int value, String label) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("value", value);
        map.put("label", label);
        return map;
    }
}