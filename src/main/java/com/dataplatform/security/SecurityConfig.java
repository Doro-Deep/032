package com.dataplatform.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.dataplatform.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;

/**
 * Spring Security配置类
 * 配置安全认证相关的规则
 * 
 * 权限分级说明：
 * - ROLE_SUPER_ADMIN（超级管理员）：拥有所有权限
 * - ROLE_ADMIN（管理员）：拥有管理权限，包括数据源管理、任务管理等
 * - ROLE_USER（普通用户）：只能查看和执行自己的任务
 * 
 * 重要说明：
 * - 使用 hasAuthority() 而非 hasRole()，避免前缀混淆
 * - hasRole("ADMIN") 会自动添加 ROLE_ 前缀，变成检查 ROLE_ADMIN
 * - hasAuthority("ROLE_ADMIN") 直接检查指定字符串，不添加前缀
 * 
 * 数据库中角色编码：
 * - SUPER_ADMIN (UserDetailsServiceImpl 会自动添加 ROLE_ 前缀)
 * - ADMIN (UserDetailsServiceImpl 会自动添加 ROLE_ 前缀)
 * - USER (UserDetailsServiceImpl 会自动添加 ROLE_ 前缀)
 * 
 * @author DataPlatform Team
 */
@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private UserDetailsService userDetailsService;

    /**
     * 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 认证管理器
     */
    @Bean
    @Override
    public AuthenticationManager authenticationManagerBean() throws Exception {
        return super.authenticationManagerBean();
    }

    /**
     * 配置认证方式
     */
    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder());
    }

    /**
     * 配置HTTP安全规则
     */
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            // 禁用CSRF（因为使用JWT）
            .csrf().disable()
            
            // 会话管理：不使用Session
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            
            .and()
            
            // 配置请求授权规则
            .authorizeRequests()
            
            // 登录注册接口放行
            .antMatchers("/auth/login", "/auth/register", "/auth/refresh").permitAll()
            
            // Swagger/API文档放行
            .antMatchers("/doc.html", "/swagger-resources/**", "/v2/api-docs", "/webjars/**").permitAll()
            
            // 健康检查放行
            .antMatchers("/actuator/**").permitAll()
            .antMatchers("/health").permitAll()
            
            // 超级管理员权限：用户管理、角色管理
            .antMatchers("/system/user/**").hasAuthority("ROLE_SUPER_ADMIN")
            .antMatchers("/system/role/**").hasAuthority("ROLE_SUPER_ADMIN")
            .antMatchers("/system/permission/**").hasAuthority("ROLE_SUPER_ADMIN")
            
            // 管理员权限：数据源管理、任务管理、日志查看
            .antMatchers("/datasource/**").hasAnyAuthority("ROLE_SUPER_ADMIN", "ROLE_ADMIN")
            .antMatchers("/task/**").hasAnyAuthority("ROLE_SUPER_ADMIN", "ROLE_ADMIN")
            .antMatchers("/clean-rule/**").hasAnyAuthority("ROLE_SUPER_ADMIN", "ROLE_ADMIN")
            .antMatchers("/diff/**").hasAnyAuthority("ROLE_SUPER_ADMIN", "ROLE_ADMIN")
            
            // 日志查看：所有登录用户都可以查看自己的日志
            .antMatchers("/log/my").authenticated()
            .antMatchers("/log/**").hasAnyAuthority("ROLE_SUPER_ADMIN", "ROLE_ADMIN")
            
            // 其他所有请求都需要认证
            .anyRequest().authenticated()
            
            .and()
            
            // 配置异常处理
            .exceptionHandling()
            // 未认证处理
            .authenticationEntryPoint((request, response, authException) -> {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                PrintWriter out = response.getWriter();
                Result<Void> result = Result.error(401, "未登录或Token已过期，请重新登录");
                out.write(new ObjectMapper().writeValueAsString(result));
                out.flush();
                out.close();
            })
            // 权限不足处理
            .accessDeniedHandler((request, response, accessDeniedException) -> {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                PrintWriter out = response.getWriter();
                Result<Void> result = Result.error(403, "权限不足，无法访问该资源");
                out.write(new ObjectMapper().writeValueAsString(result));
                out.flush();
                out.close();
            });
        
        // 添加JWT过滤器
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    }
}
