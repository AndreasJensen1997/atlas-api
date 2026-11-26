package app.utils.security;

import app.entities.User;
import app.exceptions.ApiException;
import app.services.UserService;
import io.javalin.http.Context;
import lombok.extern.slf4j.Slf4j;
import io.javalin.http.HttpStatus;
import io.javalin.http.HandlerType;

@Slf4j
public class SecurityFilter {

    public static void verifyToken(Context ctx, UserService userService) {

        if (ctx.method() == HandlerType.OPTIONS) {
            return; // preflight har aldrig et token
        }

        if (ctx.path().startsWith("/api/v1/auth/")) {
            return;
        }

        String header = ctx.header("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }
        String token = header.substring(7).trim();

        try {
            Integer userId = JWTToken.verifyTokenAndGetUserId(token);
            User user = userService.getById(userId);

            ctx.attribute("userId", user.getId());
            ctx.attribute("role", user.getRole());

        } catch (Exception e) {
            log.debug("Token rejected: {}", e.getMessage());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid token: " + e.getMessage());
        }
    }
}
