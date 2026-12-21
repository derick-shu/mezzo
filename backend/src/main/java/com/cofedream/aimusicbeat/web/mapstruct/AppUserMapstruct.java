package com.cofedream.aimusicbeat.web.mapstruct;

import com.cofedream.aimusicbeat.web.domain.AppUser;
import com.cofedream.aimusicbeat.web.dto.AppLoginUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * @date 2025-06-20
 */
@Mapper
public interface AppUserMapstruct {
    @Mapping(target = "username", source = "deviceCode")
    @Mapping(target = "password", source = "deviceCode")
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "unionId", ignore = true)
    @Mapping(target = "token", ignore = true)
    @Mapping(target = "phoneNumber", ignore = true)
    @Mapping(target = "os", ignore = true)
    @Mapping(target = "openId", ignore = true)
    @Mapping(target = "loginTime", ignore = true)
    @Mapping(target = "loginLocation", ignore = true)
    @Mapping(target = "ipaddr", ignore = true)
    @Mapping(target = "expireTime", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "deptId", ignore = true)
    @Mapping(target = "browser", ignore = true)
    @Mapping(target = "avatar", ignore = true)
    @Mapping(target = "appId", ignore = true)
    AppLoginUser toAppLoginUser(AppUser appUser);
}
