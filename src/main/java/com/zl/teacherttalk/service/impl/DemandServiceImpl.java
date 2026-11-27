package com.zl.teacherttalk.service.impl;

import com.zl.teacherttalk.common.BusinessException;
import com.zl.teacherttalk.common.ErrorCode;
import com.zl.teacherttalk.common.PageResult;
import com.zl.teacherttalk.dto.DemandCreateRequest;
import com.zl.teacherttalk.dto.DemandResponse;
import com.zl.teacherttalk.dto.DemandScheduleResponse;
import com.zl.teacherttalk.dto.DemandViewRow;
import com.zl.teacherttalk.dto.WeeklyScheduleRequest;
import com.zl.teacherttalk.entity.Demand;
import com.zl.teacherttalk.entity.DemandSchedule;
import com.zl.teacherttalk.entity.User;
import com.zl.teacherttalk.mapper.DemandMapper;
import com.zl.teacherttalk.mapper.DemandScheduleMapper;
import com.zl.teacherttalk.mapper.UserMapper;
import com.zl.teacherttalk.security.CurrentUserContext;
import com.zl.teacherttalk.service.DemandPermissionPolicy;
import com.zl.teacherttalk.service.DemandService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class DemandServiceImpl implements DemandService {

    private static final Logger log = LoggerFactory.getLogger(DemandServiceImpl.class);

    private static final Set<String> SUBJECTS = Set.of(
            "MATH", "CHINESE", "ENGLISH", "PHYSICS", "CHEMISTRY",
            "BIOLOGY", "HISTORY", "GEOGRAPHY", "POLITICS", "OTHER"
    );
    private static final Set<String> GRADES = Set.of(
            "PRIMARY_1", "PRIMARY_2", "PRIMARY_3", "PRIMARY_4", "PRIMARY_5",
            "PRIMARY_6", "JUNIOR_1", "JUNIOR_2", "JUNIOR_3",
            "SENIOR_1", "SENIOR_2", "SENIOR_3"
    );
    private static final Set<String> TEACHING_MODES = Set.of("ONLINE", "OFFLINE", "HYBRID");
    private static final Set<String> DAYS_OF_WEEK = Set.of(
            "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY",
            "FRIDAY", "SATURDAY", "SUNDAY"
    );
    private static final Set<String> STATUSES = Set.of(
            DemandPermissionPolicy.STATUS_PENDING,
            DemandPermissionPolicy.STATUS_ACCEPTED,
            DemandPermissionPolicy.STATUS_COMPLETED,
            DemandPermissionPolicy.STATUS_CANCELLED
    );
    private static final Map<String, Integer> DAY_ORDER = Map.of(
            "MONDAY", 1,
            "TUESDAY", 2,
            "WEDNESDAY", 3,
            "THURSDAY", 4,
            "FRIDAY", 5,
            "SATURDAY", 6,
            "SUNDAY", 7
    );

    private final DemandMapper demandMapper;
    private final DemandScheduleMapper demandScheduleMapper;
    private final UserMapper userMapper;
    private final DemandPermissionPolicy permissionPolicy;

    public DemandServiceImpl(
            DemandMapper demandMapper,
            DemandScheduleMapper demandScheduleMapper,
            UserMapper userMapper,
            DemandPermissionPolicy permissionPolicy
    ) {
        this.demandMapper = demandMapper;
        this.demandScheduleMapper = demandScheduleMapper;
        this.userMapper = userMapper;
        this.permissionPolicy = permissionPolicy;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<DemandResponse> listDemands(
            int page,
            int size,
            String subject,
            String status,
            String dayOfWeek
    ) {
        requireActiveUser();
        String normalizedSubject = normalizeOptionalCode(subject);
        String normalizedStatus = normalizeRequiredCode(status);
        String normalizedDay = normalizeOptionalCode(dayOfWeek);
        validateOptionalCode("subject", normalizedSubject, SUBJECTS);
        validateCode("status", normalizedStatus, STATUSES);
        validateOptionalCode("dayOfWeek", normalizedDay, DAYS_OF_WEEK);

        long offset = (long) (page - 1) * size;
        LocalDate today = LocalDate.now();
        long total = demandMapper.countPublicDemands(
                normalizedSubject,
                normalizedStatus,
                normalizedDay,
                today
        );
        List<DemandViewRow> rows = demandMapper.selectPublicDemandPage(
                normalizedSubject,
                normalizedStatus,
                normalizedDay,
                today,
                offset,
                size
        );
        return toDemandPage(rows, page, size, total);
    }

    @Override
    @Transactional
    public DemandResponse createDemand(DemandCreateRequest request) {
        User user = requireActiveUser();
        permissionPolicy.requireCanPublish(user);
        validateCreateRequest(request);

        LocalDateTime now = LocalDateTime.now();
        Demand demand = new Demand();
        demand.setPublisherId(user.getId());
        demand.setTitle(request.title());
        demand.setSubject(request.subject());
        demand.setGrade(request.grade());
        demand.setBudget(request.budget());
        demand.setDescription(request.description());
        demand.setStartDate(request.startDate());
        demand.setEndDate(request.endDate());
        demand.setTeachingMode(request.teachingMode());
        demand.setLocation(request.location());
        demand.setStatus(DemandPermissionPolicy.STATUS_PENDING);
        demand.setCreatedAt(now);
        demand.setUpdatedAt(now);

        if (demandMapper.insert(demand) != 1 || demand.getId() == null) {
            throw new IllegalStateException("需求单写入失败");
        }
        List<WeeklyScheduleRequest> schedules = normalizeSchedules(request.weeklySchedule());
        saveSchedules(demand.getId(), schedules, now);
        log.info(
                "需求单发布成功: demandId={}, publisherId={}, scheduleCount={}",
                demand.getId(),
                user.getId(),
                schedules.size()
        );
        return loadDemandResponse(demand.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public DemandResponse getDemand(Long demandId) {
        requireActiveUser();
        return loadDemandResponse(demandId);
    }

    @Override
    @Transactional
    public DemandResponse acceptDemand(Long demandId) {
        User user = requireActiveUser();
        Demand demand = requireDemand(demandId);
        permissionPolicy.requireCanAccept(user, demand);
        if (demand.getEndDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ErrorCode.CONFLICT, "需求已过结束日期");
        }

        int affectedRows = demandMapper.acceptDemand(
                demandId,
                user.getId(),
                LocalDateTime.now(),
                LocalDate.now()
        );
        if (affectedRows != 1) {
            log.warn("需求接单状态冲突: demandId={}, userId={}", demandId, user.getId());
            throw new BusinessException(ErrorCode.CONFLICT, "需求已被接单或状态已变化");
        }
        log.info("需求接单成功: demandId={}, acceptedBy={}", demandId, user.getId());
        return loadDemandResponse(demandId);
    }

    @Override
    @Transactional
    public DemandResponse cancelDemand(Long demandId) {
        User user = requireActiveUser();
        Demand demand = requireDemand(demandId);
        permissionPolicy.requireCanCancel(user, demand);
        int affectedRows = DemandPermissionPolicy.STATUS_PENDING.equals(demand.getStatus())
                ? demandMapper.cancelPendingDemand(demandId, user.getId(), LocalDateTime.now())
                : demandMapper.cancelAcceptedDemand(demandId, user.getId(), LocalDateTime.now());
        if (affectedRows != 1) {
            log.warn("需求取消状态冲突: demandId={}, userId={}", demandId, user.getId());
            throw new BusinessException(ErrorCode.CONFLICT, "需求状态已变化，请刷新后重试");
        }
        log.info("需求取消成功: demandId={}, userId={}", demandId, user.getId());
        return loadDemandResponse(demandId);
    }

    @Override
    @Transactional
    public DemandResponse completeDemand(Long demandId) {
        User user = requireActiveUser();
        Demand demand = requireDemand(demandId);
        permissionPolicy.requireCanComplete(user, demand);
        int affectedRows = demandMapper.completeDemand(
                demandId,
                user.getId(),
                LocalDateTime.now()
        );
        if (affectedRows != 1) {
            log.warn("需求完成状态冲突: demandId={}, userId={}", demandId, user.getId());
            throw new BusinessException(ErrorCode.CONFLICT, "需求状态已变化，请刷新后重试");
        }
        log.info("需求完成成功: demandId={}, publisherId={}", demandId, user.getId());
        return loadDemandResponse(demandId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<DemandResponse> listMyDemands(String type, int page, int size) {
        User user = requireActiveUser();
        String normalizedType = type == null ? "" : type.strip().toLowerCase(Locale.ROOT);
        long offset = (long) (page - 1) * size;
        if ("published".equals(normalizedType)) {
            long total = demandMapper.countMyPublishedDemands(user.getId());
            List<DemandViewRow> rows = demandMapper.selectMyPublishedDemandPage(
                    user.getId(),
                    offset,
                    size
            );
            return toDemandPage(rows, page, size, total);
        }
        if ("accepted".equals(normalizedType)) {
            long total = demandMapper.countMyAcceptedDemands(user.getId());
            List<DemandViewRow> rows = demandMapper.selectMyAcceptedDemandPage(
                    user.getId(),
                    offset,
                    size
            );
            return toDemandPage(rows, page, size, total);
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "type 只能是 published 或 accepted");
    }

    private void validateCreateRequest(DemandCreateRequest request) {
        validateCode("subject", request.subject(), SUBJECTS);
        validateCode("grade", request.grade(), GRADES);
        validateCode("teachingMode", request.teachingMode(), TEACHING_MODES);
        if (request.budget() == null || request.budget().signum() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "预算必须大于 0");
        }
        if (request.startDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "开始日期不能早于当天");
        }
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "结束日期不能早于开始日期");
        }
        boolean requiresLocation = !"ONLINE".equals(request.teachingMode());
        if (requiresLocation && (request.location() == null || request.location().isBlank())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "线下或混合授课必须填写地点");
        }
    }

    private List<WeeklyScheduleRequest> normalizeSchedules(
            List<WeeklyScheduleRequest> weeklySchedule
    ) {
        if (weeklySchedule == null || weeklySchedule.isEmpty() || weeklySchedule.size() > 14) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "每周必须填写 1～14 个时间段");
        }

        List<WeeklyScheduleRequest> schedules = new ArrayList<>();
        Set<String> uniqueSlots = new HashSet<>();
        Map<String, List<WeeklyScheduleRequest>> slotsByDay = new HashMap<>();
        for (WeeklyScheduleRequest schedule : weeklySchedule) {
            validateSchedule(schedule);
            String slotKey = schedule.dayOfWeek() + "|" + schedule.startTime()
                    + "|" + schedule.endTime();
            if (!uniqueSlots.add(slotKey)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "每周时间段不能重复");
            }
            schedules.add(schedule);
            slotsByDay.computeIfAbsent(schedule.dayOfWeek(), ignored -> new ArrayList<>())
                    .add(schedule);
        }
        validateNoOverlap(slotsByDay);
        schedules.sort(
                Comparator.comparingInt(
                                (WeeklyScheduleRequest schedule) -> DAY_ORDER.get(schedule.dayOfWeek())
                        )
                        .thenComparing(WeeklyScheduleRequest::startTime)
                        .thenComparing(WeeklyScheduleRequest::endTime)
        );
        return schedules;
    }

    private void validateSchedule(WeeklyScheduleRequest schedule) {
        if (schedule == null || schedule.startTime() == null || schedule.endTime() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "每周时间段不能为空");
        }
        String dayOfWeek = normalizeRequiredCode(schedule.dayOfWeek());
        validateCode("dayOfWeek", dayOfWeek, DAYS_OF_WEEK);
        if (!schedule.startTime().isBefore(schedule.endTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "时间段结束时间必须晚于开始时间");
        }
    }

    private void validateNoOverlap(Map<String, List<WeeklyScheduleRequest>> slotsByDay) {
        for (List<WeeklyScheduleRequest> daySlots : slotsByDay.values()) {
            daySlots.sort(Comparator.comparing(WeeklyScheduleRequest::startTime));
            for (int index = 1; index < daySlots.size(); index++) {
                if (daySlots.get(index).startTime()
                        .isBefore(daySlots.get(index - 1).endTime())) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "同一星期的上课时间不能重叠");
                }
            }
        }
    }

    private void saveSchedules(
            Long demandId,
            List<WeeklyScheduleRequest> schedules,
            LocalDateTime now
    ) {
        for (WeeklyScheduleRequest request : schedules) {
            DemandSchedule schedule = new DemandSchedule();
            schedule.setDemandId(demandId);
            schedule.setDayOfWeek(request.dayOfWeek());
            schedule.setStartTime(request.startTime());
            schedule.setEndTime(request.endTime());
            schedule.setCreatedAt(now);
            schedule.setUpdatedAt(now);
            if (demandScheduleMapper.insert(schedule) != 1) {
                throw new IllegalStateException("每周时间段写入失败");
            }
        }
    }

    private PageResult<DemandResponse> toDemandPage(
            List<DemandViewRow> rows,
            int page,
            int size,
            long total
    ) {
        Map<Long, List<DemandSchedule>> schedulesByDemandId = loadSchedules(rows);
        List<DemandResponse> demands = rows.stream()
                .map(row -> toDemandResponse(
                        row,
                        schedulesByDemandId.getOrDefault(row.getId(), List.of())
                ))
                .toList();
        return PageResult.of(demands, page, size, total);
    }

    private Map<Long, List<DemandSchedule>> loadSchedules(List<DemandViewRow> rows) {
        if (rows.isEmpty()) {
            return Map.of();
        }
        List<Long> demandIds = rows.stream().map(DemandViewRow::getId).toList();
        Map<Long, List<DemandSchedule>> schedulesByDemandId = new HashMap<>();
        for (DemandSchedule schedule : demandScheduleMapper.selectByDemandIds(demandIds)) {
            schedulesByDemandId
                    .computeIfAbsent(schedule.getDemandId(), ignored -> new ArrayList<>())
                    .add(schedule);
        }
        return schedulesByDemandId;
    }

    private DemandResponse loadDemandResponse(Long demandId) {
        DemandViewRow row = demandMapper.selectDemandView(demandId);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求单不存在");
        }
        return toDemandResponse(row, demandScheduleMapper.selectByDemandId(demandId));
    }

    private DemandResponse toDemandResponse(
            DemandViewRow row,
            List<DemandSchedule> schedules
    ) {
        List<DemandScheduleResponse> weeklySchedule = schedules.stream()
                .map(schedule -> new DemandScheduleResponse(
                        schedule.getDayOfWeek(),
                        schedule.getStartTime(),
                        schedule.getEndTime()
                ))
                .toList();
        return new DemandResponse(
                row.getId(),
                row.getPublisherId(),
                row.getPublisherNickname(),
                row.getPublisherAvatarUrl(),
                row.getTitle(),
                row.getSubject(),
                row.getGrade(),
                row.getBudget(),
                row.getDescription(),
                row.getStartDate(),
                row.getEndDate(),
                row.getTeachingMode(),
                row.getLocation(),
                row.getStatus(),
                row.getAcceptedBy(),
                row.getAcceptedByNickname(),
                row.getAcceptedByAvatarUrl(),
                weeklySchedule,
                row.getCreatedAt(),
                row.getUpdatedAt()
        );
    }

    private User requireActiveUser() {
        Long userId = CurrentUserContext.requireUserId();
        User user = userMapper.selectById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    private Demand requireDemand(Long demandId) {
        Demand demand = demandMapper.selectById(demandId);
        if (demand == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "需求单不存在");
        }
        return demand;
    }

    private void validateOptionalCode(String field, String value, Set<String> allowed) {
        if (value != null) {
            validateCode(field, value, allowed);
        }
    }

    private void validateCode(String field, String value, Set<String> allowed) {
        if (!allowed.contains(value)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, field + " 取值不合法");
        }
    }

    private String normalizeOptionalCode(String value) {
        return value == null || value.isBlank() ? null : normalizeRequiredCode(value);
    }

    private String normalizeRequiredCode(String value) {
        return value == null ? null : value.strip().toUpperCase(Locale.ROOT);
    }
}
