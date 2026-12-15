package com.ashutosh.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form for adding a comment. */
@Getter
@Setter
public class CommentForm {

    @NotBlank(message = "A comment can't be empty.")
    @Size(max = 1000, message = "A comment can be at most 1000 characters.")
    private String body;
}
