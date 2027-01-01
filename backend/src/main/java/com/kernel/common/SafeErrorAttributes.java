package com.kernel.common;

import java.util.Map;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;

/**
 * Decides what an error reply says. Only a message we wrote ourselves, in a {@link ResponseStatusException}, is shown.
 * Any other exception may name tables, SQL or Java classes, so its reply is a plain sentence. The full details of a
 * server error still go to the server's log.
 */
@Component
public class SafeErrorAttributes extends DefaultErrorAttributes {

    static final String SERVER_ERROR = "Something went wrong on our side. Please try again.";
    public static final String BAD_VALUES = "Please check the values you entered.";

    @Override
    public Map<String, Object> getErrorAttributes(WebRequest request, ErrorAttributeOptions options) {
        Map<String, Object> attributes = super.getErrorAttributes(request, options);
        attributes.put("message", message(getError(request), attributes.get("status")));
        return attributes;
    }

    private static String message(Throwable error, Object status) {
        if (error instanceof ResponseStatusException ours && ours.getReason() != null) {
            return ours.getReason();
        }
        int code = status instanceof Integer s ? s : 500;
        if (code >= 500) return SERVER_ERROR;
        if (code == 400) return BAD_VALUES;
        return code == 404 ? "Not found." : "Request failed.";
    }
}
