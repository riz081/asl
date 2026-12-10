package com.inspection.dto;

/** E6: to, actor, note. `to` di-parse manual agar nilai asing dijawab 400 + field "to". */
public record TransitionRequest(
        String to,
        String actor,
        String note) {
}