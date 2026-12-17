package com.bugflow.module.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bugflow.module.project.entity.Version;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface VersionMapper extends BaseMapper<Version> {
}
