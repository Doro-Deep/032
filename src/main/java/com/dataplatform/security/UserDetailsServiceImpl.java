package com.dataplatform.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataplatform.entity.SysUser;
import com.dataplatform.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户详情服务实现类
 * 用于Spring Security加载用户信息
 * 
 * @author DataPlatform Team
 */
@Slf4j
@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 查询用户信息
        SysUser user = sysUserMapper.selectByUsername(username);
        
        if (user == null) {
            log.error("用户不存在: {}", username);
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        
        // 检查用户状态
        if (user.getStatus() == null || user.getStatus() != 1) {
            log.error("用户已禁用: {}", username);
            throw new UsernameNotFoundException("用户已禁用，请联系管理员");
        }
        
        // 获取用户角色列表
        List<String> roleCodes = sysUserMapper.selectRoleCodesByUserId(user.getId());
        
        // 获取用户权限列表
        List<String> permissionCodes = sysUserMapper.selectPermissionCodesByUserId(user.getId());
        
        // 构建权限列表
        List<GrantedAuthority> authorities = new ArrayList<>();
        
        // 添加角色权限（ROLE_前缀是Spring Security要求的）
        for (String roleCode : roleCodes) {
            if (!roleCode.startsWith("ROLE_")) {
                roleCode = "ROLE_" + roleCode;
            }
            authorities.add(new SimpleGrantedAuthority(roleCode));
        }
        
        // 添加权限
        for (String permissionCode : permissionCodes) {
            authorities.add(new SimpleGrantedAuthority(permissionCode));
        }
        
        log.debug("用户 {} 登录成功，角色: {}, 权限数: {}", 
                username, roleCodes, authorities.size());
        
        // 返回Spring Security的User对象
        return new User(
                user.getUsername(),
                user.getPassword(),
                authorities
        );
    }

    /**
     * 根据用户ID加载用户信息
     */
    public UserDetails loadUserById(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        
        if (user == null) {
            log.error("用户不存在: {}", userId);
            throw new UsernameNotFoundException("用户不存在");
        }
        
        return loadUserByUsername(user.getUsername());
    }
}
