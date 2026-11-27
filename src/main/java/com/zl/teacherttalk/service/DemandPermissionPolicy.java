package com.zl.teacherttalk.service;

import com.zl.teacherttalk.common.BusinessException;
import com.zl.teacherttalk.common.ErrorCode;
import com.zl.teacherttalk.entity.Demand;
import com.zl.teacherttalk.entity.User;
import org.springframework.stereotype.Component;

@Component
public class DemandPermissionPolicy {

    public static final String ROLE_STUDENT = "STUDENT";
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_ACCEPTED = "ACCEPTED";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    public void requireCanPublish(User user) {
        requireActive(user);
    }

    public void requireCanAccept(User user, Demand demand) {
        requireActive(user);
        if (!ROLE_STUDENT.equals(user.getRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有大学生可以接单");
        }
        if (user.getId().equals(demand.getPublisherId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能接自己发布的需求");
        }
        requireStatus(demand, STATUS_PENDING);
    }

    public void requireCanCancel(User user, Demand demand) {
        requireActive(user);
        if (STATUS_PENDING.equals(demand.getStatus())) {
            if (!user.getId().equals(demand.getPublisherId())) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "只有发布者可以取消待接单需求");
            }
            return;
        }
        if (STATUS_ACCEPTED.equals(demand.getStatus())) {
            boolean participant = user.getId().equals(demand.getPublisherId())
                    || user.getId().equals(demand.getAcceptedBy());
            if (!participant) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "只有需求双方可以取消已接单需求");
            }
            return;
        }
        throw new BusinessException(ErrorCode.CONFLICT, "当前状态不能取消");
    }

    public void requireCanComplete(User user, Demand demand) {
        requireActive(user);
        if (!user.getId().equals(demand.getPublisherId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有发布者可以完成需求");
        }
        requireStatus(demand, STATUS_ACCEPTED);
    }

    private void requireActive(User user) {
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
    }

    private void requireStatus(Demand demand, String expectedStatus) {
        if (!expectedStatus.equals(demand.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT);
        }
    }
}
