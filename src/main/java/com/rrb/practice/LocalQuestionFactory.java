package com.rrb.practice;

import java.util.*;

/** Original syllabus-style templates with computed answer keys; no network dependency. */
final class LocalQuestionFactory {
  static final int MATH_MODELS = 22, REASONING_MODELS = 18;
  private final Random r;

  LocalQuestionFactory(Random r) {
    this.r = r;
  }

  private int n(int lo, int hi) {
    return lo + r.nextInt(hi - lo + 1);
  }

  private Question choice(
      String section,
      String topic,
      String stem,
      String correct,
      List<String> distractors,
      String hint,
      String explanation) {
    var options = new ArrayList<String>();
    options.add(correct);
    for (String d : distractors) if (!options.contains(d) && options.size() < 4) options.add(d);
    if (options.size() != 4) throw new IllegalArgumentException("Four unique choices required");
    Collections.shuffle(options, r);
    return new Question(
        0, section, topic, stem, options, options.indexOf(correct), hint, explanation);
  }

  private Question num(
      String section,
      String topic,
      String stem,
      long answer,
      String unit,
      String hint,
      String explanation) {
    long step = Math.max(1, Math.abs(answer) / 10), offset = n(1, 3) * step;
    var wrong = new ArrayList<String>();
    for (long x :
        new long[] {
          answer + offset,
          answer + 2 * offset,
          answer > offset ? answer - offset : answer + 3 * offset
        }) wrong.add(x + unit);
    return choice(section, topic, stem, answer + unit, wrong, hint, explanation);
  }

  Question math(int model, int level) {
    String s = "Mathematics";
    int a = n(3 + level, 12 + level * 10),
        b = n(2, 10 + level),
        c = n(2, 9),
        p = 5 * n(2, 5 + level),
        q = 5 * n(1, 4 + level);
    return switch (model % MATH_MODELS) {
      case 0 -> {
        int cost = 100 * a, sp = cost * (100 + p) / 100;
        if (level > 1) {
          int marked = 100 * (100 + p) * a;
          int sale = marked * (100 - q) / 100;
          int cp = 10000 * a;
          int profit = 100 * (sale - cp) / cp;
          if ((sale - cp) * 100 % cp == 0 && profit > 0)
            yield num(
                s,
                "Profit and loss",
                "A shop marks an item costing ₹"
                    + cp
                    + " at ₹"
                    + marked
                    + " and offers "
                    + q
                    + "% discount. Find its actual profit percentage.",
                profit,
                "%",
                "Apply the discount first. Profit % = (SP−CP)/CP × 100.",
                "SP = ₹"
                    + sale
                    + "; profit = ("
                    + sale
                    + "−"
                    + cp
                    + ")/"
                    + cp
                    + " × 100 = "
                    + profit
                    + "%.");
        }
        yield num(
            s,
            "Profit and loss",
            "An article costs ₹"
                + cost
                + " and is sold for ₹"
                + sp
                + ". Find the profit percentage.",
            p,
            "%",
            "Profit % = (SP − CP)/CP × 100; SP = selling price, CP = cost price.",
            "(" + sp + " − " + cost + ")/" + cost + " × 100 = " + p + "%.");
      }
      case 1 -> {
        int principal = 100 * a,
            rate = n(4, 15),
            years = n(1, level + 2),
            si = principal * rate * years / 100;
        yield num(
            s,
            "Simple interest",
            "Find simple interest on ₹"
                + principal
                + " at "
                + rate
                + "% per annum for "
                + years
                + " years.",
            si,
            "",
            "SI = P × R × T / 100; P principal, R annual rate, T years.",
            "SI = " + principal + " × " + rate + " × " + years + "/100 = ₹" + si + ".");
      }
      case 2 -> {
        int principal = 10000 * b,
            rate = n(2, 10),
            ci = principal * ((100 + rate) * (100 + rate) - 10000) / 10000;
        yield num(
            s,
            "Compound interest",
            "Find the compound interest on ₹"
                + principal
                + " for 2 years at "
                + rate
                + "% per annum, compounded annually.",
            ci,
            "",
            "CI = P[(1+R/100)^T−1]. P principal, R annual rate, T time in years.",
            "CI = " + principal + " × [(" + (100 + rate) + "/100)^2−1] = ₹" + ci + ".");
      }
      case 3 -> {
        int total = 100 * a;
        yield num(
            s,
            "Percentage",
            "A student scores "
                + total * p / 100
                + " marks out of "
                + total
                + ". What percentage did the student score?",
            p,
            "%",
            "Percentage = marks obtained ÷ total marks × 100.",
            "(" + total * p / 100 + "/" + total + ") × 100 = " + p + "%.");
      }
      case 4 -> {
        int x = a * c, y = b * c;
        yield num(
            s,
            "Ratio and proportion",
            "Two quantities are in the ratio "
                + a
                + ":"
                + b
                + ". Their sum is "
                + (x + y)
                + ". Find the first quantity.",
            x,
            "",
            "First share = total × first ratio term ÷ sum of ratio terms.",
            "(" + x + " + " + y + ") × " + a + "/(" + a + " + " + b + ") = " + x + ".");
      }
      case 5 -> average(a, b, level);
      case 6 -> work(a, b, level);
      case 7 -> {
        int speed = 5 * a, time = n(2, 5 + level);
        if (level > 1) {
          int stop = n(1, 3), journey = time + stop, dist = speed * journey * time;
          yield num(
              s,
              "Average speed",
              "A bus covers "
                  + dist
                  + " km in "
                  + time
                  + " hours of driving and stops for "
                  + stop
                  + " hours. What is the average speed including the stop?",
              speed * time,
              " km/h",
              "Overall average speed = total distance ÷ total elapsed time including stops.",
              "" + dist + " ÷ (" + time + " + " + stop + ") = " + speed * time + " km/h.");
        }
        yield num(
            s,
            "Time and distance",
            "A bus covers "
                + speed * time
                + " km in "
                + time
                + " hours at constant speed. Find its average speed.",
            speed,
            " km/h",
            "Speed = distance ÷ time.",
            "" + speed * time + " ÷ " + time + " = " + speed + " km/h.");
      }
      case 8 -> {
        int len = 2 * a, width = b;
        yield num(
            s,
            "Mensuration",
            "A rectangular garden is "
                + len
                + " m long and "
                + width
                + " m wide. Find its perimeter.",
            2 * (len + width),
            " m",
            "Rectangle perimeter = 2(l+b); l length and b breadth.",
            "2(" + len + " + " + width + ") = " + 2 * (len + width) + " m.");
      }
      case 9 -> {
        int root = a, coef = b, rhs = coef * root + c;
        yield num(
            s,
            "Algebra",
            "Solve " + coef + "x + " + c + " = " + rhs + ".",
            root,
            "",
            "Isolate x by subtracting the constant and dividing by the coefficient.",
            "x = (" + rhs + "−" + c + ")/" + coef + " = " + root + ".");
      }
      case 10 -> {
        int base = 5 * a, high = 2 * b;
        yield num(
            s,
            "Mensuration",
            "Find the area of a triangle with base " + base + " cm and height " + high + " cm.",
            base * high / 2,
            " cm²",
            "Area = ½ × base × perpendicular height.",
            "½ × " + base + " × " + high + " = " + base * high / 2 + " cm².");
      }
      case 11 -> {
        int salary = 100 * a, after = salary * (100 + p) / 100;
        yield num(
            s,
            "Percentage change",
            "A monthly allowance of ₹"
                + salary
                + " increases by "
                + p
                + "%. What is the new allowance?",
            after,
            "",
            "New amount = original × (100 + increase %)/100.",
            "" + salary + " × " + (100 + p) + "/100 = ₹" + after + ".");
      }
      case 12 -> {
        int x = 100 * a, discount = x * p / 100;
        yield num(
            s,
            "Discount",
            "A marked price is ₹"
                + x
                + ". A discount of "
                + p
                + "% is offered. Find the selling price.",
            x - discount,
            "",
            "SP = marked price × (100−discount %)/100.",
            "" + x + "−" + discount + " = ₹" + (x - discount) + ".");
      }
      case 13 -> {
        int k = 2 * a;
        yield num(
            s,
            "HCF and LCM",
            "Find the least common multiple of " + 3 * k + " and " + 5 * k + ".",
            15 * k,
            "",
            "Factor out the common factor, then find the LCM of the coprime factors.",
            "LCM = " + k + " × 3 × 5 = " + 15 * k + ".");
      }
      case 14 -> {
        int numerator = a * b;
        yield num(
            s,
            "Fractions",
            "A tank contains "
                + numerator
                + " litres. Exactly 1/"
                + b
                + " is drained. How many litres remain?",
            numerator - a,
            " L",
            "Remaining = total − (total × fraction drained).",
            "" + numerator + "−" + numerator + "/" + b + " = " + (numerator - a) + " L.");
      }
      case 15 -> {
        int alpha = n(20, 75);
        yield num(
            s,
            "Geometry",
            "Two angles of a triangle are "
                + alpha
                + "° and "
                + (alpha + 15)
                + "°. Find the third angle.",
            180 - 2 * alpha - 15,
            "°",
            "Angles in a triangle sum to 180°.",
            "180 − " + alpha + " − " + (alpha + 15) + " = " + (180 - 2 * alpha - 15) + "°.");
      }
      case 16 -> {
        int k = n(2, 12 + level);
        yield num(
            s,
            "Trigonometry",
            "In a right triangle, an acute angle has opposite side "
                + 3 * k
                + " cm and hypotenuse "
                + 5 * k
                + " cm. What is the adjacent side?",
            4 * k,
            " cm",
            "Use sin θ = opposite/hypotenuse and cos θ = adjacent/hypotenuse; or Pythagoras.",
            "Adjacent = √((" + 5 * k + ")²−(" + 3 * k + ")²) = " + 4 * k + " cm.");
      }
      case 17 -> {
        int x = a + b;
        int[] values = {x + 3, x - 4, x, x + 9, x - 1};
        yield num(
            s,
            "Statistics",
            "Find the median of " + Arrays.toString(values) + ".",
            x,
            "",
            "Arrange values in ascending order; for five values choose the third.",
            "The numbers in order are "
                + (x - 4)
                + ", "
                + (x - 1)
                + ", "
                + x
                + ", "
                + (x + 3)
                + ", "
                + (x + 9)
                + ". Median = "
                + x
                + ".");
      }
      case 18 -> {
        int k = n(2, 15 + level), side = 3 * k;
        yield num(
            s,
            "Geometry",
            "The side of a square is " + side + " cm. What is its area?",
            (long) side * side,
            " cm²",
            "Square area = side × side.",
            side + " × " + side + " = " + side * side + " cm².");
      }
      case 19 -> {
        int k = n(2, 20 + level), base = 3 * k, height = 4 * k;
        yield num(
            s,
            "Trigonometry",
            "From a point on level ground "
                + base
                + " m away from the foot of a vertical pole, tan θ = 4/3, where θ is the angle of"
                + " elevation to the top. What is the height?",
            height,
            " m",
            "tan θ = opposite ÷ adjacent.",
            "Height = " + base + " × 4/3 = " + height + " m.");
      }
      case 20 -> {
        int x = a + b;
        int[] values = {x + 1, x - 3, x, x + 6, x - 4};
        yield num(
            s,
            "Statistics",
            "What is the arithmetic mean of " + Arrays.toString(values) + "?",
            x,
            "",
            "Mean = sum of observations ÷ count.",
            "The sum is " + (5 * x) + ". Divide by 5 = " + x + ".");
      }
      default -> {
        int side = n(2, 15 + level), count = n(2, 5 + level);
        yield num(
            s,
            "Mensuration",
            "A solid cube has an edge of "
                + side
                + " cm. What is the total volume of "
                + count
                + " identical cubes?",
            (long) count * side * side * side,
            " cm³",
            "Volume of one cube = side³.",
            "Total volume = "
                + count
                + " × "
                + side
                + "³ = "
                + ((long) count * side * side * side)
                + " cm³.");
      }
    };
  }

  Question reasoning(int model, int level) {
    String s = "Reasoning";
    int a = n(4, 20 + level * 8), b = n(3, 15 + level * 5), c = n(2, 10);
    boolean right = r.nextBoolean();
    return switch (model % REASONING_MODELS) {
      case 0 ->
          num(
              s,
              "Direction sense",
              "A person walks "
                  + a
                  + " m north, then "
                  + b
                  + " m east, then "
                  + a
                  + " m south. How far is the person from the start?",
              b,
              " m",
              "Cancel opposite movements.",
              "North and south cancel; the remaining displacement is " + b + " m east.");
      case 1 ->
          num(
              s,
              "Ranking",
              "A candidate has rank "
                  + a
                  + " from the left and rank "
                  + b
                  + " from the right in a row. How many people are in the row?",
              a + b - 1,
              "",
              "Total = left rank + right rank − 1.",
              "" + a + " + " + b + " − 1 = " + (a + b - 1) + ".");
      case 2 ->
          num(
              s,
              "Venn diagram",
              "In a group of "
                  + (a + b + c)
                  + " people, "
                  + (a + c)
                  + " like tea and "
                  + (b + c)
                  + " like coffee. Everyone likes at least one. How many like both?",
              c,
              "",
              "Both = tea + coffee − total.",
              "" + (a + c) + " + " + (b + c) + " − " + (a + b + c) + " = " + c + ".");
      case 3 ->
          num(
              s,
              "Calendar",
              "If today is Monday, after "
                  + (7 * a + b)
                  + " days, how many days after Monday in the weekly cycle will it be? (Monday ="
                  + " 0)",
              b % 7,
              "",
              "A week repeats every 7 days; use remainder.",
              "" + (7 * a + b) + " mod 7 = " + b % 7 + ", counting Monday as zero.");
      case 4 -> {
        String d = right ? "right" : "left";
        yield choice(
            s,
            "Direction sense",
            "Facing north, a person turns "
                + d
                + ", then turns "
                + d
                + " again. Which direction is the person facing?",
            "South",
            List.of("North", "East", "West"),
            "Each right or left turn is 90°.",
            "Two turns in the same direction make 180°, so south.");
      }
      case 5 ->
          num(
              s,
              "Ordering",
              "In a queue of "
                  + (a + b + c)
                  + " students, "
                  + a
                  + " are ahead of Ravi. What is Ravi's rank from the front?",
              a + 1,
              "",
              "Rank equals number of people ahead plus one.",
              "" + a + " + 1 = " + (a + 1) + ".");
      case 6 ->
          num(
              s,
              "Logical arrangement",
              "There are "
                  + a
                  + " rows with "
                  + b
                  + " seats each. If exactly "
                  + c
                  + " seats are empty, how many people are seated?",
              a * b - c,
              "",
              "Multiply rows by seats, then subtract empty seats.",
              "" + a + " × " + b + " − " + c + " = " + (a * b - c) + ".");
      case 7 ->
          num(
              s,
              "Data interpretation",
              "A survey records "
                  + a
                  + " red, "
                  + b
                  + " blue and "
                  + c
                  + " green choices. How many choices were not red?",
              b + c,
              "",
              "Add the categories other than red.",
              "" + b + " + " + c + " = " + (b + c) + ".");
      case 8 -> clock(level);
      case 9 ->
          num(
              s,
              "Seating arrangement",
              "In a line, "
                  + a
                  + " people are seated to the left of Meena and "
                  + b
                  + " to her right. How many people are seated including Meena?",
              a + b + 1,
              "",
              "Add left and right and include the named person.",
              "" + a + " + " + b + " + 1 = " + (a + b + 1) + ".");
      case 10 ->
          num(
              s,
              "Logical reasoning",
              "From "
                  + (a + b)
                  + " boxes, "
                  + a
                  + " are labelled A and the remaining boxes are labelled B. Each B box contains "
                  + c
                  + " balls. How many balls are in B boxes?",
              b * c,
              "",
              "Find the B boxes by subtraction, then multiply.",
              "(" + a + " + " + b + " − " + a + ") × " + c + " = " + (b * c) + ".");
      case 11 ->
          num(
              s,
              "Order and comparison",
              "A race has "
                  + (a + b + c)
                  + " runners. Kiran finishes at rank "
                  + a
                  + ", and Sunil finishes "
                  + b
                  + " places after Kiran. What is Sunil's rank?",
              a + b,
              "",
              "Add the number of positions to the earlier rank.",
              "" + a + " + " + b + " = " + (a + b) + ".");
      case 12 -> syllogism(level);
      case 13 -> analogy(level);
      case 14 -> bloodRelation(level);
      case 15 -> numberSeries(level);
      case 16 -> alphabetSeries(level);
      default -> coding(level);
    };
  }

  private Question average(int a, int b, int level) {
    String section = "Mathematics";
    int mean = a + b + 10;
    if (level == 1) {
      int x = mean - a, y = mean + b, z = 3 * mean - x - y;
      return num(
          section,
          "Average",
          "The average of "
              + x
              + ", "
              + y
              + " and a third number is "
              + mean
              + ". Find the third number.",
          z,
          "",
          "Total = average × count.",
          "3 × " + mean + " − " + x + " − " + y + " = " + z + ".");
    }
    int count = level == 2 ? 4 : 6;
    int added = mean + count * b;
    int newMean = mean + b;
    return num(
        section,
        "Average",
        "The average of "
            + (count - 1)
            + " values is "
            + mean
            + ". One more value is included and the average becomes "
            + newMean
            + ". Find the added value.",
        added,
        "",
        "Added value = new total − old total.",
        count + " × " + newMean + " − " + (count - 1) + " × " + mean + " = " + added + ".");
  }

  private Question work(int a, int b, int level) {
    String section = "Mathematics";
    int x = 6 * a, y = 3 * a, together = 2 * a;
    if (level == 1)
      return num(
          section,
          "Time and work",
          "A can finish a job in "
              + x
              + " days and B in "
              + y
              + " days. How many days do they take together?",
          together,
          " days",
          "Combined rate = 1/A + 1/B.",
          "1/(1/" + x + " + 1/" + y + ") = " + together + " days.");
    if (level == 2) {
      int solo = 3 * a;
      return num(
          section,
          "Time and work",
          "A and B together complete a job in "
              + together
              + " days. A alone takes "
              + x
              + " days. How many days does B alone take?",
          solo,
          " days",
          "B's rate = combined rate − A's rate.",
          "1/(1/" + together + " − 1/" + x + ") = " + solo + " days.");
    }
    int soloDays = 2 * a;
    return num(
        section,
        "Time and work",
        "A can finish a job in "
            + x
            + " days, B in "
            + y
            + " days. A works alone for "
            + soloDays
            + " days and leaves. B alone finishes the rest. How many more days does B take?",
        2L * a,
        " days",
        "Remaining work = 1 − A’s work; divide by B’s rate.",
        "A completes 1/3; B completes 2/3 in 2 × " + a + " = " + 2 * a + " days.");
  }

  private Question clock(int level) {
    String section = "Reasoning";
    int h = n(1, 12), minute = level == 1 ? 0 : 2 * n(1, 29);
    int angle = Math.abs(30 * (h % 12) + minute / 2 - 6 * minute);
    angle = Math.min(angle, 360 - angle);
    var alternatives = new ArrayList<String>();
    for (int offset : new int[] {15, 30, 45, 60, 75}) {
      int wrong = (angle + offset) % 181;
      if (wrong != angle) alternatives.add(wrong + "°");
    }
    return choice(
        section,
        "Clock",
        String.format(
            Locale.ROOT,
            "What is the smaller angle between the hour and minute hands at %d:%02d?",
            h,
            minute),
        angle + "°",
        alternatives,
        "Hour hand moves 30°/hour and 0.5°/minute; minute hand moves 6°/minute.",
        "Difference = |30 × "
            + (h % 12)
            + " − 5.5 × "
            + minute
            + "|; take the smaller angle = "
            + angle
            + "°.");
  }

  private Question syllogism(int level) {
    String[][] groups = {
      {"roses", "flowers", "plants"},
      {"sparrows", "birds", "animals"},
      {"squares", "rectangles", "quadrilaterals"},
      {"novels", "books", "publications"},
      {"sedans", "cars", "vehicles"},
      {"apples", "fruits", "foods"},
      {"laptops", "computers", "devices"},
      {"doctors", "professionals", "workers"},
      {"chairs", "furniture items", "objects"},
      {"whales", "mammals", "animals"}
    };
    var g = groups[n(0, groups.length - 1)];
    String a = g[0], b = g[1], c = g[2];
    boolean yes = r.nextBoolean();
    String premises =
        level == 1
            ? "All " + a + " are " + b + ". All " + b + " are " + c + "."
            : level == 2
                ? "All "
                    + a
                    + " are "
                    + b
                    + ". "
                    + (yes ? "No " : "Some ")
                    + b
                    + (yes ? " are " : " are ")
                    + c
                    + "."
                : "Some " + a + " are " + b + ". All " + b + " are " + c + ".";
    String conclusion =
        level == 1
            ? "All " + a + " are " + c + "."
            : level == 2 ? "No " + a + " are " + c + "." : "Some " + a + " are " + c + ".";
    boolean follows = level != 2 || yes;
    // Treat the statements as hypothetical, not real-world assertions.
    return choice(
        "Reasoning",
        "Syllogism",
        "Assume these statements are true: "
            + premises
            + " Conclusion: "
            + conclusion
            + " Which is logically correct?",
        follows ? "Conclusion necessarily follows" : "Conclusion does not necessarily follow",
        List.of(
            follows ? "Conclusion does not necessarily follow" : "Conclusion necessarily follows",
            "The conclusion contradicts every statement",
            "No statement can be assumed true"),
        "Draw sets using only the given statements.",
        follows
            ? "The given set inclusions/exclusions force this conclusion."
            : "Some "
                + b
                + " being "
                + c
                + " does not tell us whether any "
                + a
                + " are "
                + c
                + ".");
  }

  private Question analogy(int level) {
    int a = n(2, 15 + level * 10), b = n(2, 15 + level * 10);
    if (level == 1) {
      int k = n(2, 7);
      return num(
          "Reasoning",
          "Analogy",
          a + " : " + a * k + " :: " + b + " : ? (same multiplication rule)",
          b * k,
          "",
          "Find the multiplier in the first pair.",
          a * k + " ÷ " + a + " = " + k + "; " + b + " × " + k + " = " + b * k + ".");
    }
    int k = n(2, 6);
    long first = level == 2 ? (long) a * a + k : (long) a * a * a + k,
        answer = level == 2 ? (long) b * b + k : (long) b * b * b + k;
    return num(
        "Reasoning",
        "Analogy",
        a
            + " : "
            + first
            + " :: "
            + b
            + " : ? (apply the same "
            + (level == 2 ? "square" : "cube")
            + "-and-add rule)",
        answer,
        "",
        "Find the constant added after the indicated power.",
        "The constant is " + k + "; applying the same rule gives " + answer + ".");
  }

  private Question bloodRelation(int level) {
    String[] names = {
      "Ravi", "Arun", "Kiran", "Meena", "Neha", "Diya", "Ajay", "Vijay", "Anu", "Maya"
    };
    int i = n(0, names.length - 1),
        j = (i + n(1, names.length - 1)) % names.length,
        k = (j + 1) % names.length;
    if (k == i) k = (k + 1) % names.length;
    String a = names[i], b = names[j], c = names[k];
    boolean father = r.nextBoolean();
    String stem, correct, explanation;
    if (level == 1) {
      stem =
          a
              + " is the "
              + (father ? "father" : "mother")
              + " of "
              + b
              + ". "
              + b
              + " is the mother of "
              + c
              + ". How is "
              + a
              + " related to "
              + c
              + "?";
      correct = father ? "Maternal grandfather" : "Maternal grandmother";
      explanation = a + " is a parent of " + c + "'s mother.";
    } else if (level == 2) {
      stem =
          a
              + " is the sister of "
              + b
              + ". "
              + b
              + " is the father of "
              + c
              + ". How is "
              + a
              + " related to "
              + c
              + "?";
      correct = "Paternal aunt";
      explanation = "A father's sister is the paternal aunt.";
    } else {
      stem =
          a
              + " is the brother of "
              + b
              + ". "
              + b
              + " is the mother of "
              + c
              + ". How is "
              + a
              + " related to "
              + c
              + "?";
      correct = "Maternal uncle";
      explanation = "A mother's brother is the maternal uncle.";
    }
    var wrong =
        new ArrayList<>(
            List.of(
                "Maternal grandfather",
                "Maternal grandmother",
                "Paternal aunt",
                "Maternal uncle",
                "Paternal grandfather",
                "Paternal grandmother"));
    wrong.remove(correct);
    Collections.shuffle(wrong, r);
    return choice(
        "Reasoning",
        "Blood relations",
        stem,
        correct,
        wrong,
        "Trace the relationships in order from the named child.",
        explanation);
  }

  private Question numberSeries(int level) {
    int a = n(2, 20), d = n(2, 9), kind = n(0, level - 1);
    var values = new ArrayList<Integer>();
    int current = a;
    String explanation, hint;
    if (kind == 0) {
      for (int i = 0; i < 5; i++) {
        values.add(current);
        current += d;
      }
      hint = "Compare successive terms.";
      explanation = "Each term increases by " + d + "; next = " + current + ".";
    } else if (kind == 1) {
      int step = n(1, 4);
      for (int i = 0; i < 5; i++) {
        values.add(current);
        current += d + i * step;
      }
      hint = "Check consecutive differences and their differences.";
      explanation =
          "Differences "
              + d
              + ", "
              + (d + step)
              + ", "
              + (d + 2 * step)
              + ", "
              + (d + 3 * step)
              + " increase by "
              + step
              + ". Next difference = "
              + (d + 4 * step)
              + "; answer "
              + current
              + ".";
    } else {
      int multiplier = n(2, 3), add = n(1, 5);
      for (int i = 0; i < 5; i++) {
        values.add(current);
        current = current * multiplier + add;
      }
      hint = "Check multiplication followed by addition.";
      explanation =
          "Multiply each term by "
              + multiplier
              + " and add "
              + add
              + ". Next term = "
              + current
              + ".";
    }
    return num(
        "Reasoning",
        "Number series",
        values.toString().replace("[", "").replace("]", "") + ", ?",
        current,
        "",
        hint,
        explanation);
  }

  private static char letter(int index) {
    return (char) ('A' + Math.floorMod(index, 26));
  }

  private Question alphabetSeries(int level) {
    int gap = n(1, 3 + level), a = n(0, 25), direction = r.nextBoolean() ? 1 : -1;
    int change = level == 1 ? 0 : n(0, level - 1);
    StringBuilder stem = new StringBuilder();
    int pos = a;
    for (int i = 0; i < 4; i++) {
      if (i > 0) stem.append(", ");
      stem.append(letter(pos));
      pos += direction * (gap + i * change);
    }
    char answer = letter(pos);
    var distractors = new ArrayList<String>();
    for (int i = 1; i <= 3; i++) distractors.add(String.valueOf(letter(answer - 'A' + i)));
    String steps =
        change == 0
            ? "Move " + gap + " places each time."
            : "The step sizes are "
                + gap
                + ", "
                + (gap + change)
                + ", "
                + (gap + 2 * change)
                + ", then "
                + (gap + 3 * change)
                + ".";
    return choice(
        "Reasoning",
        "Alphabet series",
        stem + ", ? (cycle A–Z as needed)",
        String.valueOf(answer),
        distractors,
        "Compare alphabet positions and successive steps.",
        steps
            + " Move "
            + (direction == 1 ? "forward" : "backward")
            + " through the cyclic alphabet; next is "
            + answer
            + ".");
  }

  private static String shift(String word, int k) {
    var b = new StringBuilder();
    for (char ch : word.toCharArray()) b.append(letter(ch - 'A' + k));
    return b.toString();
  }

  private static String alternatingShift(String word, int k) {
    var b = new StringBuilder();
    for (int i = 0; i < word.length(); i++)
      b.append(letter(word.charAt(i) - 'A' + (i % 2 == 0 ? k : -k)));
    return b.toString();
  }

  private Question coding(int level) {
    String[] words = {
      "TRAIN",
      "TRACK",
      "SIGNAL",
      "ENGINE",
      "STATION",
      "TICKET",
      "PLATFORM",
      "BRIDGE",
      "RIVER",
      "CLOUD",
      "BOOK",
      "RAIL",
      "WATER",
      "SCHOOL",
      "PLANT",
      "MUSIC"
    };
    int k = n(1, Math.min(8, level * 2 + 1));
    String e = words[n(0, words.length - 1)], w;
    do {
      w = words[n(0, words.length - 1)];
    } while (w.equals(e));
    int kind = n(0, level - 1);
    if (kind == 2) {
      String correct = alternatingShift(w, k);
      return choice(
          "Reasoning",
          "Coding-decoding",
          "In a code, "
              + e
              + " is written as "
              + alternatingShift(e, k)
              + ". How is "
              + w
              + " written using the same rule?",
          correct,
          List.of(
              alternatingShift(w, k - 1), alternatingShift(w, k + 1), alternatingShift(w, k + 2)),
          "Compare odd- and even-positioned letters separately.",
          "Odd-position letters move "
              + k
              + " forward; even-position letters move "
              + k
              + " backward cyclically, giving "
              + correct
              + ".");
    }
    if (kind == 1) k = -k;
    String correct = shift(w, k);
    return choice(
        "Reasoning",
        "Coding-decoding",
        "In a code, "
            + e
            + " is written as "
            + shift(e, k)
            + ". How is "
            + w
            + " written using the same rule?",
        correct,
        List.of(shift(w, k - 1), shift(w, k + 1), shift(w, k + 2)),
        "Compare corresponding letters in the example.",
        "Every letter moves "
            + Math.abs(k)
            + " alphabet positions "
            + (k > 0 ? "forward" : "backward")
            + " cyclically, giving "
            + correct
            + ".");
  }

  private record Group(String topic, String forward, String reverse, String data) {}

  static final List<Group> GROUPS =
      List.of(
          new Group(
              "Geography",
              "What is the capital of %s?",
              "%s is the capital of which Indian state?",
              "Telangana=Hyderabad;Karnataka=Bengaluru;Tamil"
                  + " Nadu=Chennai;Kerala=Thiruvananthapuram;Goa=Panaji;Maharashtra=Mumbai;Gujarat=Gandhinagar;Rajasthan=Jaipur;Odisha=Bhubaneswar;Bihar=Patna;Jharkhand=Ranchi;West"
                  + " Bengal=Kolkata;Assam=Dispur;Sikkim=Gangtok;Tripura=Agartala;Manipur=Imphal;Mizoram=Aizawl;Nagaland=Kohima;Meghalaya=Shillong;Arunachal"
                  + " Pradesh=Itanagar;Chhattisgarh=Raipur;Madhya Pradesh=Bhopal;Uttar"
                  + " Pradesh=Lucknow"),
          new Group(
              "Chemistry",
              "What is the chemical symbol of %s?",
              "Which element has the chemical symbol %s?",
              "Hydrogen=H;Helium=He;Lithium=Li;Carbon=C;Nitrogen=N;Oxygen=O;Fluorine=F;Neon=Ne;Sodium=Na;Magnesium=Mg;Aluminium=Al;Silicon=Si;Phosphorus=P;Sulfur=S;Chlorine=Cl;Potassium=K;Calcium=Ca;Iron=Fe;Copper=Cu;Zinc=Zn;Silver=Ag;Gold=Au;Mercury=Hg;Lead=Pb;Tin=Sn"),
          new Group(
              "Physics",
              "Which SI unit is used to measure %s?",
              "The SI unit %s measures which quantity?",
              "force=newton;power=watt;pressure=pascal;energy=joule;electric"
                  + " resistance=ohm;electric current=ampere;frequency=hertz;electric"
                  + " charge=coulomb;electric potential difference=volt;magnetic"
                  + " flux=weber;magnetic flux"
                  + " density=tesla;capacitance=farad;inductance=henry;luminous"
                  + " intensity=candela;thermodynamic temperature=kelvin;amount of"
                  + " substance=mole;mass=kilogram;length=metre;time=second"),
          new Group(
              "Indian polity",
              "Which Article of the Indian Constitution deals with %s?",
              "Article %s of the Indian Constitution relates to which subject?",
              "equality before law=14;untouchability abolition=17;protection of life and personal"
                  + " liberty=21;right to education=21A;freedom of conscience and"
                  + " religion=25;constitutional remedies=32;uniform civil code=44;fundamental"
                  + " duties=51A;President of India=52;Vice-President of India=63;Comptroller and"
                  + " Auditor-General=148;Finance Commission=280;Election"
                  + " Commission=324;constitutional amendment procedure=368"),
          new Group(
              "History",
              "In which year did the following event occur: %s?",
              "Which listed event occurred in %s?",
              "Battle of Plassey=1757;Battle of Buxar=1764;Permanent Settlement of"
                  + " Bengal=1793;Foundation of Indian National Congress=1885;Partition of"
                  + " Bengal=1905;Jallianwala Bagh massacre=1919;Dandi March=1930;Quit India"
                  + " Movement=1942;Independence of India=1947;Constitution came into"
                  + " force=1950;First general elections began in India=1951"),
          new Group(
              "Computer fundamentals",
              "What is the full form of %s?",
              "Which acronym stands for %s?",
              "CPU=Central Processing Unit;RAM=Random Access Memory;ROM=Read Only"
                  + " Memory;URL=Uniform Resource Locator;HTTP=Hypertext Transfer"
                  + " Protocol;HTML=Hypertext Markup Language;USB=Universal Serial Bus;LAN=Local"
                  + " Area Network;WAN=Wide Area Network;DNS=Domain Name System;PDF=Portable"
                  + " Document Format;SQL=Structured Query Language;GUI=Graphical User"
                  + " Interface;IP=Internet Protocol;SMTP=Simple Mail Transfer Protocol;FTP=File"
                  + " Transfer Protocol"),
          new Group(
              "Biology and nutrition",
              "Which condition is typically associated with deficiency of %s?",
              "Deficiency of which nutrient is classically associated with %s?",
              "vitamin A=night blindness;vitamin C=scurvy;vitamin D=rickets in children;vitamin"
                  + " B1=beriberi;iodine=goitre;iron=iron-deficiency anaemia"),
          new Group(
              "General science",
              "Which organ or structure carries out this function: %s?",
              "Which function is performed by %s?",
              "pumps blood=heart;filters blood to form urine=kidneys;produces bile=liver;absorbs"
                  + " most digested nutrients=small intestine;controls body actions=brain;gas"
                  + " exchange in lungs=alveoli;photosynthesis in plant"
                  + " cells=chloroplasts;transport of water in plants=xylem;transport of sugars in"
                  + " plants=phloem"),
          new Group(
              "General science",
              "Which process is described by %s?",
              "What does %s describe?",
              "liquid becoming gas at its surface below boiling point=evaporation;gas becoming"
                  + " liquid=condensation;solid becoming liquid=melting;liquid becoming"
                  + " solid=freezing;solid becoming gas directly=sublimation;light energy converted"
                  + " into chemical energy in plants=photosynthesis;water moving through a"
                  + " selectively permeable membrane from higher to lower water potential=osmosis"),
          new Group(
              "Chemical compounds",
              "What is the chemical formula of %s?",
              "Which compound has the formula %s?",
              "water=H₂O;carbon dioxide=CO₂;sodium chloride=NaCl;ammonia=NH₃;methane=CH₄;calcium"
                  + " carbonate=CaCO₃;sodium bicarbonate=NaHCO₃;hydrochloric acid=HCl;sulfuric"
                  + " acid=H₂SO₄;sodium hydroxide=NaOH"),
          new Group(
              "Biology",
              "Which term means %s?",
              "Which description matches %s?",
              "basic structural and functional unit of life=cell;group of similar cells performing"
                  + " a function=tissue;hereditary unit of DNA=gene;chromosome-containing body of a"
                  + " typical eukaryotic cell=nucleus;site of most ATP production in aerobic"
                  + " eukaryotic cells=mitochondrion;cell structure responsible for protein"
                  + " synthesis=ribosome"),
          new Group(
              "Physics",
              "Which scientific principle is described by %s?",
              "Which description matches %s?",
              "opposing relative motion between surfaces=friction;upward force exerted by a fluid"
                  + " on an immersed body=buoyancy;bending of light when passing between"
                  + " media=refraction;bouncing of light from a surface=reflection;splitting white"
                  + " light into a spectrum=dispersion;property of resisting changes to state of"
                  + " motion=inertia"),
          new Group(
              "Environment",
              "Which term describes %s?",
              "Which description matches %s?",
              "variety of living organisms=biodiversity;organisms and their physical surroundings"
                  + " interacting as a system=ecosystem;large-scale removal of forest"
                  + " cover=deforestation;gradual increase in the average temperature of"
                  + " Earth=global warming;growing trees on non-forested land=afforestation"),
          new Group(
              "Geography",
              "On which continent is %s located?",
              "Which listed location is on %s?",
              "Sahara Desert=Africa;Amazon Rainforest=South America;Great Victoria"
                  + " Desert=Australia;Gobi Desert=Asia;Alps=Europe;Rocky Mountains=North America"),
          new Group(
              "Books and authors",
              "Who wrote %s?",
              "Which of these works was written by %s?",
              "Discovery of India=Jawaharlal Nehru;Gitanjali=Rabindranath Tagore;Godan=Munshi"
                  + " Premchand;Anandamath=Bankim Chandra Chattopadhyay;Malgudi Days=R. K."
                  + " Narayan;Train to Pakistan=Khushwant Singh;The Guide=R. K. Narayan;Midnight's"
                  + " Children=Salman Rushdie;The White Tiger=Aravind Adiga;The God of Small"
                  + " Things=Arundhati Roy;A Suitable Boy=Vikram Seth;India Wins Freedom=Abul Kalam"
                  + " Azad;Arthashastra=Kautilya;Akbarnama=Abul Fazl"));

  List<Question> awareness() {
    List<Question> out = new ArrayList<>();
    for (Group g : GROUPS) {
      var rows = Arrays.stream(g.data().split(";")).map(x -> x.split("=", 2)).toList();
      for (String[] row : rows)
        for (boolean reverse : new boolean[] {false, true}) {
          int target = reverse ? 0 : 1, query = 1 - target;
          // Avoid ambiguous reverse questions where two supplied facts share the same answer.
          if (reverse && rows.stream().filter(x -> x[query].equals(row[query])).count() != 1)
            continue;
          var wrong = new ArrayList<String>();
          for (String[] x : rows)
            if (!x[target].equals(row[target]) && !wrong.contains(x[target])) wrong.add(x[target]);
          Collections.shuffle(wrong, r);
          out.add(
              choice(
                  "General Awareness",
                  g.topic(),
                  String.format(reverse ? g.reverse() : g.forward(), row[query]),
                  row[target],
                  wrong,
                  "Recall the relevant standard fact and rule out the other choices.",
                  row[0] + " — " + row[1] + "."));
        }
    }
    addCurrentAffairs(out);
    // Interleave shuffled topic buckets rather than letting the biggest static group
    // dominate every selected prefix. This is a practice mix, not official RRB weights.
    Map<String, List<Question>> buckets = new LinkedHashMap<>();
    for (Question q : out) buckets.computeIfAbsent(q.topic(), k -> new ArrayList<>()).add(q);
    List<String> topics = new ArrayList<>(buckets.keySet());
    Collections.shuffle(topics, r);
    buckets.values().forEach(bucket -> Collections.shuffle(bucket, r));
    List<Question> balanced = new ArrayList<>(out.size());
    boolean remaining;
    do {
      remaining = false;
      for (String topic : topics) {
        var bucket = buckets.get(topic);
        int quota = topic.equals("Current affairs") ? 3 : 1;
        for (int i = 0; i < quota && !bucket.isEmpty(); i++) {
          balanced.add(bucket.removeLast());
          remaining = true;
        }
      }
    } while (remaining);
    return balanced;
  }

  private void addCurrentAffairs(List<Question> out) {
    String s = "General Awareness", t = "Current affairs";
    out.add(
        choice(
            s,
            t,
            "Which country won the 2025 ICC Men's Champions Trophy?",
            "India",
            List.of("New Zealand", "Australia", "South Africa"),
            "Recall the March 2025 final.",
            "India defeated New Zealand in Dubai. Source:"
                + " https://www.icc-cricket.com/news/live-india-and-new-zealand-on-crossroads-in-the-champions-trophy-final"));
    out.add(
        choice(
            s,
            t,
            "In which city was the 2025 ICC Men's Champions Trophy final played?",
            "Dubai",
            List.of("Lahore", "Karachi", "Colombo"),
            "Recall the 2025 title match venue.",
            "The final took place in Dubai. Source:"
                + " https://www.icc-cricket.com/media-releases/rohit-leads-india-to-icc-men-s-champions-trophy-glory"));
    out.add(
        choice(
            s,
            t,
            "On which date did ISRO first complete SpaDeX satellite docking?",
            "16 January 2025",
            List.of("29 January 2025", "13 March 2025", "20 April 2025"),
            "Recall the first successful docking, not undocking or the second docking.",
            "ISRO successfully docked the two satellites on 16 January 2025. Source:"
                + " https://www.isro.gov.in/spadex_docking.html"));
    out.add(
        choice(
            s,
            t,
            "Which organisation collaborated with ISRO on the NISAR satellite mission?",
            "NASA",
            List.of("ESA", "JAXA", "Roscosmos"),
            "Expand NISAR.",
            "NISAR is a joint NASA–ISRO synthetic aperture radar mission. Source:"
                + " https://www.nasa.gov/news-release/nasa-isro-satellite-lifts-off-to-track-earths-changing-surfaces/"));
    out.add(
        choice(
            s,
            t,
            "Which Brazilian city hosted the 2025 UN climate conference COP30?",
            "Belém",
            List.of("Brasília", "Rio de Janeiro", "São Paulo"),
            "Recall the November 2025 venue.",
            "COP30 took place in Belém, Brazil. Source:"
                + " https://unfccc.int/process/bodies/supreme-bodies/conference-of-the-parties-cop"));
    out.add(
        choice(
            s,
            t,
            "Which city hosted COP31 in November 2026?",
            "Antalya",
            List.of("Baku", "Belém", "Dubai"),
            "Recall the UNFCCC conference host city for 2026.",
            "UNFCCC lists Antalya for COP31. Source:"
                + " https://unfccc.int/process/bodies/supreme-bodies/conference-of-the-parties-cop"));
    out.add(
        choice(
            s,
            t,
            "Which two cities were associated with the 2026 Winter Olympics?",
            "Milano and Cortina",
            List.of("Paris and Lyon", "Rome and Naples", "Oslo and Bergen"),
            "Recall the official Games name.",
            "Milano Cortina was the 2026 Winter Games. Source:"
                + " https://support.olympics.com/hc/en-gb/articles/43002165477267-Where-and-when-will-the-2026-Olympic-Winter-Games-take-place"));
    out.add(
        choice(
            s,
            t,
            "Which city will host the 2028 Summer Olympic Games?",
            "Los Angeles",
            List.of("Paris", "Tokyo", "Brisbane"),
            "Recall the IOC decision for the 2024 and 2028 Games.",
            "IOC awarded the 2028 Summer Games to Los Angeles. Source:"
                + " https://www.olympics.com/ioc/faq/sports-programme-and-results/where-will-the-next-olympic-games-be-held"));
    out.add(
        choice(
            s,
            t,
            "Which country won the 2026 ICC Men's T20 World Cup?",
            "India",
            List.of("New Zealand", "Australia", "England"),
            "Recall the 2026 final in Ahmedabad.",
            "India beat New Zealand in the 2026 final to retain the title. Source:"
                + " https://www.icc-cricket.com/tournaments/mens-t20-world-cup-2026/news/live-india-new-zealand-chase-world-cup-glory?appview=true"));
    out.add(
        choice(
            s,
            t,
            "Which city hosted the 2026 ICC Men's T20 World Cup final?",
            "Ahmedabad",
            List.of("Mumbai", "Kolkata", "Chennai"),
            "Recall the host venue for the title match.",
            "India defeated New Zealand at Ahmedabad. Source:"
                + " https://www.icc-cricket.com/tournaments/mens-t20-world-cup-2026/news/live-india-new-zealand-chase-world-cup-glory?appview=true"));
    out.add(
        choice(
            s,
            t,
            "Which country won the 2026 ICC Women's T20 World Cup?",
            "Australia",
            List.of("England", "India", "South Africa"),
            "Recall the final held at Lord's.",
            "Australia won the final against England. Source:"
                + " https://www.icc-cricket.com/tournaments/womens-t20-worldcup-2026/news/england-australia-final-womens-t20-world-cup-2026"));
    out.add(
        choice(
            s,
            t,
            "Which country won the 2026 FIFA Men's World Cup?",
            "Spain",
            List.of("Argentina", "England", "France"),
            "Recall the final in New Jersey.",
            "Spain defeated Argentina 1–0 after extra time. Source:"
                + " https://www.fifa.com/en/articles/final-tournament-standings"));
    out.add(
        choice(
            s,
            t,
            "How many nations jointly hosted the 2026 FIFA Men's World Cup?",
            "3",
            List.of("1", "2", "4"),
            "Recall the North American hosts.",
            "Canada, Mexico and the United States jointly hosted the tournament. Source:"
                + " https://www.fifa.com/en/tournaments/mens/worldcup/2026/articles/knockout-stage-match-schedule-bracket"));
    out.add(
        choice(
            s,
            t,
            "Which country won its first ICC Women's ODI Cricket World Cup in 2025?",
            "India",
            List.of("South Africa", "Australia", "England"),
            "Recall the November 2025 final.",
            "India won the 2025 final against South Africa. Source:"
                + " https://www.icc-cricket.com/news/india-clinch-historic-first-icc-women-s-cricket-world-cup-title"));
    out.add(
        choice(
            s,
            t,
            "Which Indian astronaut participated in the Axiom-4 mission to the International Space"
                + " Station in 2025?",
            "Shubhanshu Shukla",
            List.of("Rakesh Sharma", "Kalpana Chawla", "Sunita Williams"),
            "Recall the ISRO Gaganyatri selected for the 2025 mission.",
            "Shubhanshu Shukla returned after the 18-day ISS scientific mission. Source:"
                + " https://www.isro.gov.in/Axiom04_mission_successfully_concluded_return_ISRO_Gaganyatri_ShubhanshuShukla.html"));
    out.add(
        choice(
            s,
            t,
            "Which space centre launched the NASA–ISRO NISAR satellite on 30 July 2025?",
            "Satish Dhawan Space Centre",
            List.of("Kennedy Space Center", "Vikram Sarabhai Space Centre", "Baikonur Cosmodrome"),
            "Recall the launch site in Sriharikota.",
            "NISAR launched from Satish Dhawan Space Centre, Sriharikota. Source:"
                + " https://www.nasa.gov/news-release/nasa-isro-satellite-lifts-off-to-track-earths-changing-surfaces/"));
    out.add(
        choice(
            s,
            t,
            "In which month of 2025 did ISRO demonstrate a second successful SpaDeX docking and"
                + " power transfer?",
            "April",
            List.of("January", "March", "June"),
            "This was after the initial January docking.",
            "The second docking was on 20 April and power transfer on 21 April 2025. Source:"
                + " https://www.isro.gov.in/Spadex_Successful_demonstration_of_Second_Docking_and_Power_Transfer.html"));
    out.add(
        choice(
            s,
            t,
            "Who was awarded the 2025 Nobel Peace Prize?",
            "Maria Corina Machado",
            List.of("Nihon Hidankyo", "Narges Mohammadi", "Abiy Ahmed"),
            "Recall the announcement by the Norwegian Nobel Committee.",
            "The prize was awarded to Maria Corina Machado. Source:"
                + " https://www.nobelprize.org/uploads/2025/10/press-peaceprize2025.pdf"));
  }
}
