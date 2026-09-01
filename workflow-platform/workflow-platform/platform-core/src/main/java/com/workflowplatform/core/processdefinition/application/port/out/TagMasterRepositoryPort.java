package com.workflowplatform.core.processdefinition.application.port.out;

import com.workflowplatform.core.processdefinition.application.view.TagMasterView;
import java.util.List;

public interface TagMasterRepositoryPort {
    List<TagMasterView> list(String search, int limit);
    void ensureTagsExist(List<String> tagNames);
}
