package com.zl.teacherttalk.service;

import com.zl.teacherttalk.common.PageResult;
import com.zl.teacherttalk.dto.DemandCreateRequest;
import com.zl.teacherttalk.dto.DemandResponse;

public interface DemandService {

    PageResult<DemandResponse> listDemands(
            int page,
            int size,
            String subject,
            String status,
            String dayOfWeek
    );

    DemandResponse createDemand(DemandCreateRequest request);

    DemandResponse getDemand(Long demandId);

    DemandResponse acceptDemand(Long demandId);

    DemandResponse cancelDemand(Long demandId);

    DemandResponse completeDemand(Long demandId);

    PageResult<DemandResponse> listMyDemands(String type, int page, int size);
}
