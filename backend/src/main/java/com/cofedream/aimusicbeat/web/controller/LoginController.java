package com.cofedream.aimusicbeat.web.controller;

import com.cofedream.aimusicbeat.core.domain.R;
import com.cofedream.aimusicbeat.core.utils.IpUtils;
import com.cofedream.aimusicbeat.security.service.TokenService;
import com.cofedream.aimusicbeat.web.dto.AppLoginUser;
import com.cofedream.aimusicbeat.web.dto.DeviceCodeLoginDTO;
import com.cofedream.aimusicbeat.web.service.LoginService;
import com.cofedream.aimusicbeat.web.vo.LoginVO;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login
 *
 * @date 2025-06-20
 */
@Slf4j
@RequiredArgsConstructor
@PermitAll
@RestController
@RequestMapping("/login")
public class LoginController {
    private final LoginService loginService;
    private final TokenService tokenService;

    /**
     * Device code login
     *
     * @apiNote Authorization: Bearer token
     */
    @PostMapping("/device/code")
    public R<LoginVO> deviceCode(@Valid @RequestBody DeviceCodeLoginDTO dto, HttpServletRequest request) {
        LoginVO vo = new LoginVO();
        AppLoginUser loginUser = loginService.login(dto);
        vo.setToken(tokenService.createToken(loginUser));
        vo.setLoginIp(IpUtils.getIpAddr(request));
        return R.ok(vo);
    }

}
