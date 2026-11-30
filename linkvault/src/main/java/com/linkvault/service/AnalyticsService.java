package com.linkvault.service;

import com.linkvault.model.UrlRecord;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;

@Service
public class AnalyticsService {
    private final UrlService urlService;
    public AnalyticsService(UrlService urlService) { this.urlService = urlService; }
    public Map<String, Object> getOverview() {
        List<UrlRecord> records = urlService.getAll();
        long clicks = records.stream().mapToLong(UrlRecord::getClickCount).sum();
        UrlRecord popular = records.stream().max(Comparator.comparingLong(UrlRecord::getClickCount)).orElse(null);
        List<Map<String, Object>> activity = new ArrayList<>();
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = LocalDate.now().minusDays(offset);
            long count = records.stream().filter(r -> r.getClickHistory() != null)
                    .flatMap(r -> r.getClickHistory().stream()).filter(t -> t.toLocalDate().equals(day)).count();
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", day.toString()); point.put("label", day.getDayOfWeek().toString().substring(0, 3)); point.put("clicks", count);
            activity.add(point);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalUrls", records.size()); result.put("totalClicks", clicks);
        result.put("averageClicks", records.isEmpty() ? 0 : Math.round((double) clicks / records.size() * 10.0) / 10.0);
        result.put("popularUrl", popular); result.put("activity", activity);
        result.put("topLinks", records.stream().sorted(Comparator.comparingLong(UrlRecord::getClickCount).reversed()).limit(5).toList());
        return result;
    }
}
