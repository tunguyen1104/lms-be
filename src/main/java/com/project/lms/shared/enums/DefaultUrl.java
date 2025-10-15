package com.project.lms.shared.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DefaultUrl {

    COURSE_THUMBNAIL("course_thumbnail", "https://img.freepik.com/free-psd/gradient-e-learning-template_23-2149955911.jpg"),
    DEFAULT_URL("default", "https://cdn.pixabay.com/photo/2015/10/05/22/37/blank-profile-picture-973460_960_720.png");

    private final String type;
    private final String URL;
}
