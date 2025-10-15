package com.gmail.smtp.service;


import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.*;

@Service
public class CampaignExecutionService {

    private final Map<Long, Future<?>> runningCampaigns = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public boolean isRunning(Long campaignId) {
        return runningCampaigns.containsKey(campaignId);
    }

    public void startCampaign(Long campaignId, Runnable task) {
        if (isRunning(campaignId)) return;
        Future<?> future = executor.submit(task);
        runningCampaigns.put(campaignId, future);
    }

    public void stopCampaign(Long campaignId) {
        Future<?> future = runningCampaigns.remove(campaignId);
        if (future != null) {
            future.cancel(true);
        }
    }
}