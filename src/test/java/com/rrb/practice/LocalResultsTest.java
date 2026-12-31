package com.rrb.practice;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class LocalResultsTest {
  @Test
  void historyAndPdf() throws Exception {
    var mapper = new ObjectMapper();
    var service = new LocalResults(mapper);
    var bank = new QuestionBank(mapper);
    var r = Registration.create("Test Candidate", 1, bank.questions());
    var a = new Attempt(100, 0);
    a.choose(0, bank.questions().get(0).answer());
    a.submit();
    var report = service.report(r, a, "Easy to use");
    String json = service.upsert(null, report);
    assertFalse(json.contains("9876543210"));
    assertEquals(1, service.read(service.upsert(json, report)).size());
    byte[] pdf = service.pdf(report);
    try (var doc = Loader.loadPDF(pdf)) {
      String txt = new PDFTextStripper().getText(doc);
      assertTrue(txt.contains("Test Candidate"));
      assertTrue(txt.contains("Score: 1.00 / 100"));
      assertTrue(txt.contains("Easy to use"));
      assertFalse(txt.contains("9876543210"));
    }
  }
}
