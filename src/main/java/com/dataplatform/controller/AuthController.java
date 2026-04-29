package com.dataplatform.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataplatform.common.Result;
import com.dataplatform.entity.SysUser;
import com.dataplatform.mapper.SysUserMapper;
import com.dataplatform.security.JwtTokenUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证控制器
 * 提供登录、注册、Token刷新等接口
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Api(tags = "认证管理")
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 用户登录
     */
    @ApiOperation("用户登录")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest request) {
        log.info("用户登录尝试: {}", request.getUsername());
        
        if (StrUtil.isBlank(request.getUsername()) || StrUtil.isBlank(request.getPassword())) {
            return Result.error("用户名或密码不能为空");
        }
        
        try {
            // 认证
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );
            
            SecurityContextHolder.getContext().setAuthentication(authentication);
            
            // 查询用户信息
            SysUser user = sysUserMapper.selectByUsername(request.getUsername());
            
            // 获取角色
            List<String> roleCodes = sysUserMapper.selectRoleCodesByUserId(user.getId());
            String roles = String.join(",", roleCodes);
            
            // 生成Token
            String token = jwtTokenUtil.generateToken(user.getId(), user.getUsername(), roles);
            
            // 更新最后登录时间
            user.setLastLoginTime(LocalDateTime.now());
            sysUserMapper.updateById(user);
            
            // 返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("token", token);
            result.put("userId", user.getId());
            result.put("username", user.getUsername());
            result.put("realName", user.getRealName());
            result.put("roles", roleCodes);
            
            log.info("用户登录成功: {}", request.getUsername());
            
            return Result.success("登录成功", result);
            
        } catch (Exception e) {
            log.error("用户登录失败: {}", request.getUsername(), e);
            return Result.error("用户名或密码错误");
        }
    }

    /**
     * 用户注册（仅超级管理员可用，此处简化）
     */
    @ApiOperation("用户注册")
    @PostMapping("/register")
    public Result<SysUser> register(@RequestBody RegisterRequest request) {
        log.info("用户注册尝试: {}", request.getUsername());
        
        // 检查用户名是否已存在
        SysUser existing = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, request.getUsername())
        );
        
        if (existing != null) {
            return Result.error("用户名已存在");
        }
        
        // 创建用户
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setStatus(1);
        user.setDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        
        sysUserMapper.insert(user);
        
        log.info("用户注册成功: {}", request.getUsername());
        
        return Result.success("注册成功", user);
    }

    /**
     * 刷新Token
     */
    @ApiOperation("刷新Token")
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refreshToken(
            @ApiParam("Authorization头部") @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.error(401, "无效的Token");
        }
        
        String token = authHeader.substring(7);
        
        if (!jwtTokenUtil.validateTokenFormat(token)) {
            return Result.error(401, "Token已过期或无效");
        }
        
        String newToken = jwtTokenUtil.refreshToken(token);
        
        if (newToken == null) {
            return Result.error(401, "无法刷新Token");
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("token", newToken);
        
        return Result.success("刷新成功", result);
    }

    /**
     * 获取当前登录用户信息
     */
    @ApiOperation("获取当前用户信息")
    @GetMapping("/current")
    public Result<Map<String, Object>> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return Result.error(401, "未登录");
        }
        
        String username = authentication.getName();
        SysUser user = sysUserMapper.selectByUsername(username);
        
        if (user == null) {
            return Result.error(401, "用户不存在");
        }
        
        List<String> roleCodes = sysUserMapper.selectRoleCodesByUserId(user.getId());
        List<String> permissionCodes = sysUserMapper.selectPermissionCodesByUserId(user.getId());
        
        Map<String, Object> result = new HashMap<>();
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("email", user.getEmail());
        result.put("phone", user.getPhone());
        result.put("roles", roleCodes);
        result.put("permissions", permissionCodes);
        
        return Result.success(result);
    }

    /**
     * 登录请求DTO
     */
    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    /**
     * 注册请求DTO
     */
    @Data
    public static class RegisterRequest {
        private String username;
        private String password;
        private String realName;
        private String email;
        private String phone;
    }
}
