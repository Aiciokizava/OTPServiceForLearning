package com.promoit.otp.service;

import com.promoit.otp.dao.UserDao;
import com.promoit.otp.model.User;
import com.promoit.otp.model.UserRole;
import com.promoit.otp.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

public class UserService {
    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserDao userDao;
    private final TokenService tokenService;

    public UserService(UserDao userDao, TokenService tokenService) {
        this.userDao = userDao;
        this.tokenService = tokenService;
    }

    public User register(String login, String password, UserRole role) {
        if (userDao.findByLogin(login).isPresent()) {
            throw new IllegalArgumentException("User with this login already exists");
        }
        if (role == UserRole.ADMIN && userDao.adminExists()) {
            throw new IllegalArgumentException("Administrator already exists");
        }
        User user = new User();
        user.setLogin(login);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setRole(role);
        User saved = userDao.save(user);
        log.info("Registered user login={}, role={}", login, role);
        return saved;
    }

    public String login(String login, String password) {
        Optional<User> maybeUser = userDao.findByLogin(login);
        if (maybeUser.isEmpty() || !PasswordUtil.verify(password, maybeUser.get().getPasswordHash())) {
            throw new IllegalArgumentException("Invalid login or password");
        }
        String token = tokenService.issueToken(maybeUser.get());
        log.info("User {} logged in", login);
        return token;
    }

    public List<User> listNonAdminUsers() {
        return userDao.findAllNonAdmin();
    }

    public void deleteUser(Long id) {
        userDao.deleteById(id);
        log.info("Deleted user id={}", id);
    }
}
