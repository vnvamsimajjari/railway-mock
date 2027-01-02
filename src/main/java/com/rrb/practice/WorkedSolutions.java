package com.rrb.practice;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.Map;

/** Offline, question-specific worked solutions. Never attach one to a different stem or key. */
final class WorkedSolutions {
  record Entry(String stem, String answer, String explanation) {}

  static Map<Integer, Entry> load(ObjectMapper mapper) throws Exception {
    try (InputStream in = WorkedSolutions.class.getResourceAsStream("/archived-worked-solutions.json")) {
      if (in == null) throw new IllegalStateException("Worked solution data missing");
      return mapper.readValue(in, new TypeReference<Map<Integer, Entry>>() {});
    }
  }

  static Question apply(Question q, Map<Integer, Entry> entries) {
    Entry entry = entries.get(q.id());
    if (entry == null) return q;
    if (!q.q().equals(entry.stem()) || !q.options().get(q.answer()).equals(entry.answer())
        || entry.explanation() == null || entry.explanation().isBlank()) {
      throw new IllegalStateException("Worked solution does not match archived question " + q.id());
    }
    return q.withRationale(q.hint(), entry.explanation());
  }

  private WorkedSolutions() {}
}
