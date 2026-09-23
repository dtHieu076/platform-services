import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { BulkTerminatePreviewRequest, BulkTerminateProcessInstanceRequest, MoveTokenRequest, StartProcessInstanceRequest, TerminateProcessInstanceRequest, UpdateVariableRequest, BulkTerminatePreviewResponse, BulkTerminateResponse, BpmnTargetElementResponse, ProcessInstanceDetailResponse, ProcessInstanceHistoryResponse, ProcessInstanceResponse, ProcessInstanceSummaryResponse, ProcessInstanceListItemResponse } from '../models';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
@Injectable({providedIn:'root'})
export class ProcessInstanceService {
  private readonly http=inject(TypedHttpClient); private readonly root='/api/v1/process-instances';
  private opts(environment:string,params?:Record<string,string|number|boolean|string[]|undefined>){return {environment,params};}
  processInstanceBulkTerminate(env:string,body:BulkTerminateProcessInstanceRequest,..._:unknown[]){return this.http.postJson<ApiResponse<BulkTerminateResponse>,BulkTerminateProcessInstanceRequest>(`${this.root}/bulk-terminate`,body,this.opts(env));}
  processInstanceExportListCsv(env:string,status?:string[],processDefinitionId?:string,startedAfter?:string,startedBefore?:string,..._:unknown[]){return this.http.getJson<object>(`${this.root}/export`,this.opts(env,{status,processDefinitionId,startedAfter,startedBefore}));}
  processInstanceGetBpmnXml(env:string,id:string,..._:unknown[]){return this.http.getXml(`${this.root}/${encodeURIComponent(id)}/bpmn`,this.opts(env));}
  getBpmnXml(id:string,environment:string){return this.processInstanceGetBpmnXml(environment,id);}
  processInstanceGetById(env:string,id:string,includeVariables?:boolean,includeActiveElements?:boolean,..._:unknown[]){return this.http.getJson<ApiResponse<ProcessInstanceDetailResponse>>(`${this.root}/${encodeURIComponent(id)}`,this.opts(env,{includeVariables,includeActiveElements}));}
  processInstanceGetHistory(env:string,id:string,..._:unknown[]){return this.http.getJson<ApiResponse<ProcessInstanceHistoryResponse>>(`${this.root}/${encodeURIComponent(id)}/history`,this.opts(env));}
  processInstanceGetMovableTargetElements(env:string,id:string,..._:unknown[]){return this.http.getJson<ApiResponse<Array<BpmnTargetElementResponse>>>(`${this.root}/${encodeURIComponent(id)}/bpmn/target-elements`,this.opts(env));}
  processInstanceGetSummary(env:string,id:string,..._:unknown[]){return this.http.getJson<ApiResponse<ProcessInstanceSummaryResponse>>(`${this.root}/${encodeURIComponent(id)}/summary`,this.opts(env));}
  processInstanceList(env:string,page?:number,pageSize?:number,status?:string[],processDefinitionId?:string,processKey?:string,businessKey?:string,startedByServiceId?:string,startedAfter?:string,startedBefore?:string,hasIncident?:boolean,sortBy?:string,sortDir?:string,..._:unknown[]){return this.http.getJson<PageResponse<ProcessInstanceListItemResponse>>(this.root,this.opts(env,{page,pageSize,status,processDefinitionId,processKey,businessKey,startedByServiceId,startedAfter,startedBefore,hasIncident,sortBy,sortDir}));}
  processInstanceMoveToken(env:string,id:string,body:MoveTokenRequest,..._:unknown[]){return this.http.postJson<ApiResponse<Record<string, unknown>>,MoveTokenRequest>(`${this.root}/${encodeURIComponent(id)}/move-token`,body,this.opts(env));}
  processInstancePreviewBulkTerminate(env:string,body:BulkTerminatePreviewRequest,..._:unknown[]){return this.http.postJson<ApiResponse<BulkTerminatePreviewResponse>,BulkTerminatePreviewRequest>(`${this.root}/bulk-terminate/preview`,body,this.opts(env));}
  processInstanceResume(env:string,id:string,..._:unknown[]){return this.http.postJson<ApiResponse<ProcessInstanceResponse>>(`${this.root}/${encodeURIComponent(id)}/resume`,{},this.opts(env));}
  processInstanceStart(env:string,body:StartProcessInstanceRequest,..._:unknown[]){return this.http.postJson<ApiResponse<ProcessInstanceResponse>,StartProcessInstanceRequest>(this.root,body,this.opts(env));}
  processInstanceSuspend(env:string,id:string,..._:unknown[]){return this.http.postJson<ApiResponse<ProcessInstanceResponse>>(`${this.root}/${encodeURIComponent(id)}/suspend`,{},this.opts(env));}
  processInstanceTerminate(env:string,id:string,body:TerminateProcessInstanceRequest,..._:unknown[]){return this.http.postJson<ApiResponse<ProcessInstanceResponse>,TerminateProcessInstanceRequest>(`${this.root}/${encodeURIComponent(id)}/terminate`,body,this.opts(env));}
  processInstanceUpdateVariable(env:string,id:string,body:UpdateVariableRequest,..._:unknown[]){return this.http.putJson<ApiResponse<Record<string, unknown>>,UpdateVariableRequest>(`${this.root}/${encodeURIComponent(id)}/variables`,body,this.opts(env));}
}
