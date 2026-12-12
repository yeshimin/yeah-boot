package ${model.dataPackage}.repository;

import ${model.dataPackage}.domain.entity.${table.entityClassName};
import ${model.dataPackage}.mapper.${table.entityName}Mapper;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import org.springframework.stereotype.Repository;

@Repository
public class ${table.entityName}Repo extends BaseRepo<${table.entityName}Mapper, ${table.entityClassName}> {
}
