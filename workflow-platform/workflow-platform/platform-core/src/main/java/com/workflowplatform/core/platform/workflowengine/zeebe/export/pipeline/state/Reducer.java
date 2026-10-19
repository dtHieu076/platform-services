package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import org.rocksdb.WriteBatch;

public interface Reducer {
  String valueType();

  void reduce(ZeebeExportedRecord record, PShardStateStore store, WriteBatch batch);
}
