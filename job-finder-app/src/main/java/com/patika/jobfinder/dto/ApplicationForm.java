package com.patika.jobfinder.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ApplicationForm {

    @Size(max = 1000, message = "Ön yazı en fazla 1000 karakter olabilir.")
    private String coverLetter;
}
