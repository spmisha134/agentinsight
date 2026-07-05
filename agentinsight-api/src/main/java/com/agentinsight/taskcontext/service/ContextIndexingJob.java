package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.ContextIndexingResult;
import org.springframework.stereotype.Service;

@Service
public class ContextIndexingJob {
    private final SessionContextIndexer indexer;

    public ContextIndexingJob(SessionContextIndexer indexer) {
        this.indexer = indexer;
    }

    public ContextIndexingResult backfill() {
        return indexer.indexAll();
    }

    public ContextIndexingResult incremental() {
        return indexer.indexIncremental();
    }
}
