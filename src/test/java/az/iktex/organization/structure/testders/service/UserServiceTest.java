package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Passport;
import az.iktex.organization.structure.testders.entity.User;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.PassportMapper;
import az.iktex.organization.structure.testders.mapper.UserMapper;
import az.iktex.organization.structure.testders.repository.PassportRepository;
import az.iktex.organization.structure.testders.repository.UserRepository;
import az.iktex.organization.structure.testders.request.PassportRequest;
import az.iktex.organization.structure.testders.request.UserRequest;
import az.iktex.organization.structure.testders.response.PassportResponse;
import az.iktex.organization.structure.testders.response.UserResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PassportRepository passportRepository;
    @Mock
    private PassportMapper passportMapper;

    @InjectMocks
    private UserService userService;

    private final UserRequest userReq = new UserRequest("Ali", "Aliyev", "ali@mail.az", Gender.MALE);
    private final UserResponse userResp = new UserResponse(1L, "Ali", "Aliyev", "ali@mail.az", Gender.MALE, null);
    private final PassportRequest passReq = new PassportRequest("AA1234567", LocalDate.of(2024, 1, 1), "AZ");
    private final PassportResponse passResp = new PassportResponse(1L, "AA1234567", LocalDate.of(2024, 1, 1), "AZ");

    @Test
    void createCoversDuplicateAndSuccess() {
        when(userRepository.existsByEmail("ali@mail.az")).thenReturn(true);
        assertEquals(ErrorCode.USER_ALREADY_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> userService.create(userReq)).getErrorCode());

        User user = new User();
        when(userRepository.existsByEmail("ali@mail.az")).thenReturn(false);
        when(userMapper.toEntity(userReq)).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(userResp);
        assertEquals(userResp, userService.create(userReq));
    }

    @Test
    void getByIdGetByEmailGetAllAndGetWithoutPassport() {
        User user = new User();
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(userResp);
        assertEquals(userResp, userService.getById(1L));
        when(userRepository.findByIdWithPassport(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.USER_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> userService.getById(99L)).getErrorCode());

        when(userRepository.findByEmail("ali@mail.az")).thenReturn(Optional.of(user));
        assertEquals(userResp, userService.getByEmail("ali@mail.az"));
        when(userRepository.findByEmail("x@mail.az")).thenReturn(Optional.empty());
        assertEquals(ErrorCode.USER_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> userService.getByEmail("x@mail.az")).getErrorCode());

        when(userRepository.findAllWithPassport()).thenReturn(List.of(user));
        when(userRepository.findAllByGender(Gender.MALE)).thenReturn(List.of(user));
        when(userRepository.findAllByPassportIsNull()).thenReturn(List.of(user));
        when(userMapper.toResponseList(List.of(user))).thenReturn(List.of(userResp));
        assertEquals(List.of(userResp), userService.getAll(null));
        assertEquals(List.of(userResp), userService.getAll(Gender.MALE));
        assertEquals(List.of(userResp), userService.getWithoutPassport());
    }

    @Test
    void updateAndDeleteCoverAllBranches() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> userService.update(99L, userReq));
        assertThrows(NotFoundException.class, () -> userService.delete(99L));

        User user = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("ali@mail.az", 1L)).thenReturn(true);
        assertEquals(ErrorCode.USER_EMAIL_USED,
                assertThrows(AlreadyExistsException.class, () -> userService.update(1L, userReq)).getErrorCode());

        when(userRepository.existsByEmailAndIdNot("ali@mail.az", 1L)).thenReturn(false);
        when(userMapper.toResponse(user)).thenReturn(userResp);
        assertEquals(userResp, userService.update(1L, userReq));
        verify(userMapper).updateEntity(userReq, user);

        userService.delete(1L);
        verify(userRepository).delete(user);
    }

    @Test
    void passportOperationsCoverAllBranches() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> userService.addPassport(99L, passReq));
        assertThrows(NotFoundException.class, () -> userService.deletePassport(99L));

        User user = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passportRepository.existsByUserId(1L)).thenReturn(true);
        assertEquals(ErrorCode.USER_PASSPORT_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> userService.addPassport(1L, passReq)).getErrorCode());

        when(passportRepository.existsByUserId(1L)).thenReturn(false);
        when(passportRepository.existsBySerialNumber("AA1234567")).thenReturn(true);
        assertEquals(ErrorCode.PASSPORT_SERIAL_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> userService.addPassport(1L, passReq)).getErrorCode());

        Passport passport = new Passport();
        when(passportRepository.existsBySerialNumber("AA1234567")).thenReturn(false);
        when(passportMapper.toEntity(passReq)).thenReturn(passport);
        when(passportRepository.save(passport)).thenReturn(passport);
        when(passportMapper.toResponse(passport)).thenReturn(passResp);
        assertEquals(passResp, userService.addPassport(1L, passReq));
        assertEquals(passport, user.getPassport());

        when(userRepository.existsById(99L)).thenReturn(false);
        assertThrows(NotFoundException.class, () -> userService.getPassport(99L));

        when(userRepository.existsById(1L)).thenReturn(true);
        when(passportRepository.findByUserId(1L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.PASSPORT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> userService.getPassport(1L)).getErrorCode());

        when(passportRepository.findByUserId(1L)).thenReturn(Optional.of(passport));
        assertEquals(passResp, userService.getPassport(1L));

        userService.deletePassport(1L);
        assertNull(user.getPassport());

        assertEquals(ErrorCode.PASSPORT_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> userService.deletePassport(1L)).getErrorCode());
    }
}
