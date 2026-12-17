package com.bugflow.module.issue.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bugflow.module.issue.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {
}
