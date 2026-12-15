package com.ashutosh.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form for writing a blog. Checked with Bean Validation; errors are shown next to each field. */
@Getter
@Setter
public class BlogRequest {

    @NotBlank(message = "Please give your post a title.")
    @Size(max = 255, message = "The title can be at most 255 characters.")
    private String title;

    @NotBlank(message = "Please write something before publishing.")
    @Size(max = 5000, message = "A post can be at most 5000 characters.")
    private String body;
}
