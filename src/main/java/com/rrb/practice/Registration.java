package com.rrb.practice;

import java.io.Serializable;
import java.util.*;

public record Registration(String id, String name, int paper, List<Question> questions, String mode)
    implements Serializable {
  public Registration(String id, String name, int paper, List<Question> questions) {
    this(id, name, paper, questions, "standard");
  }

  public Registration {
    if (mode == null) mode = "standard";
  }

  static Registration create(String name, int paper, List<Question> questions) {
    return create(name, paper, questions, "standard");
  }

  static Registration create(String name, int paper, List<Question> questions, String mode) {
    if (name == null || name.strip().isEmpty() || name.length() > 80)
      throw new IllegalArgumentException("Enter a valid candidate name.");
    return new Registration(
        UUID.randomUUID().toString(), name.strip(), paper, List.copyOf(questions), mode);
  }

  static String level(int paper) {
    return switch (paper) {
      case 1 -> "Simple";
      case 2 -> "Medium";
      case 3 -> "Hard";
      case 4 -> "Previous papers (mixed difficulty)";
      default -> throw new IllegalArgumentException("Unknown level");
    };
  }

  String label() {
    return switch (mode) {
      case "practice" -> "Untimed practice · " + level(paper);
      case "drill" -> "Pressure drill";
      default -> level(paper);
    };
  }
}
