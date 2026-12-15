package com.ashutosh.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form for editing a blog's text. */
@Getter
@Setter
public class BlogBodyForm {

    @NotBlank(message = "A post can't be empty.")
    @Size(max = 5000, message = "A post can be at most 5000 characters.")
    private String body;
}
