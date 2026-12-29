package lv.elker.web.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CsrfResponse {

    private final String headerName;
    private final String token;
}
