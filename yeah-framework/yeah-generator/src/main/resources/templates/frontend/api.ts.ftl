import type { PageResponse } from '@/types/api'
import type {
  ${table.entityName}CreateRequest,
  ${table.entityClassName},
  ${table.entityName}QueryParams,
  ${table.entityName}UpdateRequest,
} from '@/types/${table.domainName}'
import { request } from '@/utils/request'

export function query${table.entityName}Page(params: ${table.entityName}QueryParams) {
  return request<PageResponse<${table.entityClassName}>>({
    url: '/admin/${table.apiPath}/query',
    method: 'get',
    params,
  })
}

export function get${table.entityName}Detail(id: number) {
  return request<${table.entityClassName}>({
    url: '/admin/${table.apiPath}/detail',
    method: 'get',
    params: { id },
  })
}

export function create${table.entityName}(data: ${table.entityName}CreateRequest) {
  return request<${table.entityClassName}>({
    url: '/admin/${table.apiPath}/create',
    method: 'post',
    data,
  })
}

export function update${table.entityName}(data: ${table.entityName}UpdateRequest) {
  return request<${table.entityClassName}>({
    url: '/admin/${table.apiPath}/update',
    method: 'post',
    data,
  })
}

export function delete${table.entityName}(ids: number[]) {
  return request<void>({
    url: '/admin/${table.apiPath}/delete',
    method: 'post',
    data: { ids },
  })
}
