import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  TopicResponse,
  PageResponseTopicResponse,
} from '../../../../core/api';

export interface TopicListFilter {
  page?: number;
  pageSize?: number;
  search?: string;
  ownerTeamId?: string;
}

export const TopicListActions = createActionGroup({
  source: 'TopicList',
  events: {
    'Load List': props<{ filter: TopicListFilter }>(),
    'Load List Success': props<{ response: PageResponseTopicResponse }>(),
    'Load List Failure': props<{ error: any }>(),
    'Update Config': props<{ id: string; config: any }>(),
    'Update Config Success': props<{ response: TopicResponse }>(),
    'Update Config Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
