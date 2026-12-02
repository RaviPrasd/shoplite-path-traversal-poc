package com.shoplite.demo.orders;

import java.util.List;
import java.util.Map;

/** executedSql is returned so the demo console can show the final query string. */
public record QueryResult(String executedSql, List<Map<String, Object>> rows) {
}
