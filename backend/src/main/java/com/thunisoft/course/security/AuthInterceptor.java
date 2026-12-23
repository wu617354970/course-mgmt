package com.thunisoft.course.security;

import com.thunisoft.course.common.BizException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 除登录外全部校验 Bearer Token，并按 @RequireRole 做角色鉴权 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw BizException.unauthorized("UNAUTHORIZED", "缺少 Authorization: Bearer <token>");
        }
        CurrentUser user = jwtUtil.parse(header.substring(7).trim());
        if (user == null) {
            throw BizException.unauthorized("UNAUTHORIZED", "登录已过期，请重新登录");
        }
        UserContext.set(user);

        HandlerMethod hm = (HandlerMethod) handler;
        RequireRole rr = hm.getMethodAnnotation(RequireRole.class);
        if (rr == null) {
            rr = hm.getBeanType().getAnnotation(RequireRole.class);
        }
        if (rr != null) {
            boolean ok = false;
            for (String r : rr.value()) {
                if (r.equals(user.getRole())) {
                    ok = true;
                    break;
                }
            }
            if (!ok) {
                throw BizException.forbidden("FORBIDDEN", "当前角色无权访问该接口");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
