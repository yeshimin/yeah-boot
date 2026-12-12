package ${model.dataPackage}.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import ${model.dataPackage}.domain.entity.${table.entityClassName};
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ${table.entityName}Mapper extends BaseMapper<${table.entityClassName}> {
}
