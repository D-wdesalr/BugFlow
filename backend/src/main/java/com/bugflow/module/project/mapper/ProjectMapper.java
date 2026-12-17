package com.bugflow.module.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bugflow.module.project.entity.Project;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProjectMapper extends BaseMapper<Project> {

    /**
     * 当前用户参与的项目：自己作为项目经理，或通过版本的团队成为成员。
     */
    @Select("""
            SELECT DISTINCT p.*
            FROM project p
            LEFT JOIN version v ON v.project_id = p.id
            LEFT JOIN team_member tm ON tm.team_id = v.team_id
            WHERE p.pm_user_id = #{userId} OR tm.user_id = #{userId}
            ORDER BY p.created_at DESC
            """)
    List<Project> selectByMember(@Param("userId") Long userId);
}
