package com.zl.teacherttalk.controller;

import com.zl.teacherttalk.common.PageResult;
import com.zl.teacherttalk.common.Result;
import com.zl.teacherttalk.dto.DemandCreateRequest;
import com.zl.teacherttalk.dto.DemandResponse;
import com.zl.teacherttalk.service.DemandService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/demands")
public class DemandController {

    private final DemandService demandService;

    public DemandController(DemandService demandService) {
        this.demandService = demandService;
    }

    @GetMapping
    public Result<PageResult<DemandResponse>> listDemands(
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "必须从 1 开始")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "不能小于 1")
            @Max(value = 50, message = "不能超过 50")
            int size,
            @RequestParam(required = false) String subject,
            @RequestParam(defaultValue = "PENDING") String status,
            @RequestParam(required = false) String dayOfWeek
    ) {
        return Result.success(
                demandService.listDemands(page, size, subject, status, dayOfWeek)
        );
    }

    @PostMapping
    public Result<DemandResponse> createDemand(
            @Valid @RequestBody DemandCreateRequest request
    ) {
        return Result.success(demandService.createDemand(request));
    }

    @GetMapping("/mine")
    public Result<PageResult<DemandResponse>> listMyDemands(
            @RequestParam String type,
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "必须从 1 开始")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "不能小于 1")
            @Max(value = 50, message = "不能超过 50")
            int size
    ) {
        return Result.success(demandService.listMyDemands(type, page, size));
    }

    @GetMapping("/{id}")
    public Result<DemandResponse> getDemand(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(demandService.getDemand(id));
    }

    @PostMapping("/{id}/accept")
    public Result<DemandResponse> acceptDemand(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(demandService.acceptDemand(id));
    }

    @PostMapping("/{id}/cancel")
    public Result<DemandResponse> cancelDemand(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(demandService.cancelDemand(id));
    }

    @PostMapping("/{id}/complete")
    public Result<DemandResponse> completeDemand(
            @PathVariable("id")
            @Min(value = 1, message = "必须大于 0")
            Long id
    ) {
        return Result.success(demandService.completeDemand(id));
    }
}
