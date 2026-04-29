package com.dataplatform.security;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * JWT认证过滤器
 * 用于在每个请求中验证JWT Token
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    private UserDetailsService userDetailsService;

    @Value("${jwt.header}")
    private String header;

    @Value("${jwt.prefix}")
    private String prefix;

    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                    HttpServletResponse response, 
                                    FilterChain chain) 
            throws ServletException, IOException {
        
        // 获取请求路径
        String requestURI = request.getRequestURI();
        
        // 跳过登录相关接口
        if (requestURI.contains("/auth/login") || requestURI.contains("/auth/register") 
                || requestURI.contains("/doc.html") || requestURI.contains("/swagger-resources")
                || requestURI.contains("/v2/api-docs") || requestURI.contains("/webjars/")) {
            chain.doFilter(request, response);
            return;
        }
        
        // 从请求头中获取Token
        String authHeader = request.getHeader(header);
        
        if (authHeader == null || !authHeader.startsWith(prefix + " ")) {
            log.debug("请求头中没有找到有效的JWT Token，路径: {}", requestURI);
            chain.doFilter(request, response);
            return;
        }
        
        // 提取Token（去掉前缀）
        String token = authHeader.substring(prefix.length() + 1);
        
        if (StrUtil.isBlank(token)) {
            log.debug("Token为空，路径: {}", requestURI);
            chain.doFilter(request, response);
            return;
        }
        
        // 验证Token
        if (!jwtTokenUtil.validateTokenFormat(token)) {
            log.debug("Token格式无效，路径: {}", requestURI);
            chain.doFilter(request, response);
            return;
        }
        
        // 获取用户名
        String username = jwtTokenUtil.getUsernameFromToken(token);
        
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            // 加载用户信息
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            
            // 验证Token
            if (jwtTokenUtil.validateToken(token, userDetails)) {
                // 创建认证对象
                UsernamePasswordAuthenticationToken authentication = 
                        new UsernamePasswordAuthenticationToken(
                                userDetails, 
                                null, 
                                userDetails.getAuthorities()
                        );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                
                // 设置到Security上下文
                SecurityContextHolder.getContext().setAuthentication(authentication);
                
                log.debug("用户 {} 已认证，路径: {}", username, requestURI);
            }
        }
        
        chain.doFilter(request, response);
    }
}
