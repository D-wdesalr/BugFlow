package com.bugflow.module.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bugflow.common.BizException;
import com.bugflow.common.PageResult;
import com.bugflow.module.user.dto.UserDtos.CreateUserRequest;
import com.bugflow.module.user.dto.UserDtos.ResetPasswordRequest;
import com.bugflow.module.user.dto.UserDtos.TeamRoleView;
import com.bugflow.module.user.dto.UserDtos.UpdateUserRequest;
import com.bugflow.module.user.dto.UserDtos.UserView;
import com.bugflow.module.user.entity.User;
import com.bugflow.module.user.mapper.UserMapper;
import com.bugflow.security.TeamRoleService;
import com.bugflow.security.TeamRoleService.TeamRoleInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final TeamRoleService teamRoleService;

    public User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        return user;
    }

    public User findByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)
                .last("limit 1"));
    }

    public UserView viewOf(User user) {
        return UserView.from(user, toRoleViews(teamRoleService.teamRolesOfUser(user.getId())));
    }

    public PageResult<UserView> page(long page, long size, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getName, keyword)
                    .or().like(User::getEmail, keyword));
        }
        wrapper.orderByAsc(User::getId);
        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        Map<Long, List<TeamRoleInfo>> roles = teamRoleService.teamRolesOfUsers(
                result.getRecords().stream().map(User::getId).toList());
        List<UserView> views = result.getRecords().stream()
                .map(user -> UserView.from(user, toRoleViews(roles.getOrDefault(user.getId(), List.of()))))
                .toList();
        return PageResult.of(views, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public List<UserView> activeUsers() {
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getActive, true)
                .orderByAsc(User::getId));
        Map<Long, List<TeamRoleInfo>> roles = teamRoleService.teamRolesOfUsers(
                users.stream().map(User::getId).toList());
        return users.stream()
                .map(user -> UserView.from(user, toRoleViews(roles.getOrDefault(user.getId(), List.of()))))
                .toList();
    }

    @Transactional
    public UserView create(CreateUserRequest request) {
        if (findByUsername(request.username()) != null) {
            throw BizException.conflict("用户名已存在");
        }
        User user = new User();
        user.setUsername(request.username().trim());
        user.setName(request.name().trim());
        user.setEmail(trimToNull(request.email()));
        user.setPhone(trimToNull(request.phone()));
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setActive(true);
        userMapper.insert(user);
        return viewOf(user);
    }

    @Transactional
    public UserView update(Long id, UpdateUserRequest request) {
        User user = requireUser(id);
        user.setName(request.name().trim());
        user.setEmail(trimToNull(request.email()));
        user.setPhone(trimToNull(request.phone()));
        userMapper.updateById(user);
        return viewOf(user);
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = requireUser(id);
        user.setPassword(passwordEncoder.encode(request.password()));
        userMapper.updateById(user);
    }

    @Transactional
    public UserView updateStatus(Long id, boolean active) {
        User user = requireUser(id);
        user.setActive(active);
        userMapper.updateById(user);
        return viewOf(user);
    }

    public Map<Long, User> mapByIds(Collection<Long> ids) {
        Map<Long, User> map = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return map;
        }
        userMapper.selectBatchIds(ids).forEach(user -> map.put(user.getId(), user));
        return map;
    }

    public String displayName(Map<Long, User> users, Long id) {
        if (id == null) {
            return "未指派";
        }
        User user = users.get(id);
        return user == null ? "未知用户" : user.getName();
    }

    private List<TeamRoleView> toRoleViews(List<TeamRoleInfo> roles) {
        return roles.stream()
                .map(role -> new TeamRoleView(role.teamId(), role.teamName(),
                        role.role(), role.role().getLabel()))
                .toList();
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
