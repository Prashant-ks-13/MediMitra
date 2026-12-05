package com.medimitra.laborder.api;

import com.medimitra.laborder.domain.ResultFlag;
import com.medimitra.laborder.domain.ResultLine;
import java.util.UUID;

public record ResultLineResponse(UUID observationId, String testCode, double value, String unit, String referenceRange, ResultFlag flag) {

    public static ResultLineResponse from(ResultLine line) {
        return new ResultLineResponse(line.observationId(), line.testCode(), line.value(), line.unit(), line.referenceRange(), line.flag());
    }
}
