import { Injectable, inject } from "@angular/core";
import { TopicService, UpdateTopicConfigRequest } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";
import { SharedCacheService } from "../../../core/cache/shared-cache.service";

@Injectable({ providedIn: "root" })
export class TopicFacade {
  private readonly api = inject(TopicService);
  private readonly env = inject(EnvContextService);
  private readonly cache = inject(SharedCacheService);
  private e() { return this.env.current(); }

  // Auto-discovered topics list. Model A: badge "Unclaimed" if ownerTeamName is null.
  list(page = 1, pageSize = 20, search?: string, ownerTeamId?: string) {
    return this.api.topicList(this.e(), page, pageSize, search, ownerTeamId);
  }

  // US-030: config retry + timeout (only owner team + platform admin)
  updateConfig(id: string, request: UpdateTopicConfigRequest) {
    return this.api.topicUpdateConfig(this.e(), id, request);
  }

  invalidateCache() { this.cache.invalidateTopics(); }

  // === MODEL A: topic ownership (all TODO backend) ===
  // TODO backend: GET /topics/{id} - topic detail (config, stats, refs)
  // TODO backend: POST /topics/{id}/claim { teamId } - team claims unclaimed topic
  // TODO backend: POST /topics/{id}/transfer { toTeamId } - transfer ownership
  // TODO backend: GET /topics/{id}/services - services granted (bidirectional)
  // TODO backend: GET /topics/{id}/referenced-by - BPMN that reference (bidirectional)
  // TODO backend: GET /topics/{id}/stats - throughput, error rate
}