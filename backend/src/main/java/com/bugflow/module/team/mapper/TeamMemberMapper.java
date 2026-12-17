package com.bugflow.module.team.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bugflow.module.team.entity.TeamMember;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TeamMemberMapper extends BaseMapper<TeamMember> {
}
