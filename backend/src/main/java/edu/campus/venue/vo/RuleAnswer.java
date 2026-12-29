package edu.campus.venue.vo;

import java.util.List;

public record RuleAnswer(String answer, List<Source> sources, String version, boolean generated) {
    public record Source(String title,String content) {}
}
