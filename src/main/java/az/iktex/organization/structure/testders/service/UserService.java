package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Passport;
import az.iktex.organization.structure.testders.entity.User;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.PassportMapper;
import az.iktex.organization.structure.testders.mapper.UserMapper;
import az.iktex.organization.structure.testders.repository.PassportRepository;
import az.iktex.organization.structure.testders.repository.UserRepository;

import az.iktex.organization.structure.testders.request.PassportRequest;
import az.iktex.organization.structure.testders.request.UserRequest;
import az.iktex.organization.structure.testders.response.PassportResponse;
import az.iktex.organization.structure.testders.response.UserResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PassportRepository passportRepository;
    private final PassportMapper passportMapper;


    @Transactional
    public UserResponse create(UserRequest  userRequest) {
        if (userRepository.existsByEmail(userRequest.email()))
            throw  new AlreadyExistsException(ErrorCode.USER_ALREADY_EXISTS);
        User user = userMapper.toEntity(userRequest);
        User saved=userRepository.save(user);
        return userMapper.toResponse(saved);

    }


    public UserResponse getById(Long id) {
        User user=userRepository.findByIdWithPassport(id).orElseThrow(()->new NotFoundException(ErrorCode.USER_NOT_FOUND,id));

        return userMapper.toResponse(user);

    }

    public  UserResponse getByEmail(String email) {
        User user=userRepository.findByEmail(email).orElseThrow(()->new NotFoundException(ErrorCode.USER_NOT_FOUND,email));
        return userMapper.toResponse(user);
    }

    public List<UserResponse> getAll(Gender gender){
        if (gender==null)
            return userMapper.toResponseList(userRepository.findAllWithPassport());
        List<UserResponse> users=userMapper.toResponseList(userRepository.findAllByGender(gender));
        return users;

    }

    public List<UserResponse> getWithoutPassport(){
        List<UserResponse> users=userMapper.toResponseList(userRepository.findAllByPassportIsNull());
        return users;
    }


    @Transactional
    public UserResponse update(Long id,UserRequest userRequest){

        User user=userRepository.findById(id).orElseThrow(()->new NotFoundException(ErrorCode.STUDENT_NOT_FOUND,id));
        if (userRepository.existsByEmailAndIdNot(userRequest.email(),id)){
            throw  new AlreadyExistsException(ErrorCode.USER_EMAIL_USED);}
        userMapper.updateEntity(userRequest,user);
        return userMapper.toResponse(user);



    }
    @Transactional
    public void delete(Long id){
        User user=userRepository.findById(id).orElseThrow(()->new NotFoundException(ErrorCode.STUDENT_NOT_FOUND,id));
        userRepository.delete(user);

    }


    @Transactional
    public PassportResponse addPassport(Long userId, PassportRequest  passportRequest){
        User user=userRepository.findById(userId).orElseThrow(()->new NotFoundException(ErrorCode.STUDENT_NOT_FOUND,userId));
        if(passportRepository.existsByUserId(userId)){
            throw  new AlreadyExistsException(ErrorCode.USER_PASSPORT_EXISTS);}
        if(passportRepository.existsBySerialNumber(passportRequest.serialNumber())){
            throw  new AlreadyExistsException(ErrorCode.PASSPORT_SERIAL_EXISTS);}


        Passport passport=passportMapper.toEntity(passportRequest);
        user.setPassport(passport);
        Passport saved = passportRepository.save(passport);
        return passportMapper.toResponse(saved);
    }

    public PassportResponse getPassport(Long userId){

        if(!userRepository.existsById(userId)){
            throw  new NotFoundException(ErrorCode.STUDENT_NOT_FOUND,userId);
        }
        Passport passport=passportRepository.findByUserId(userId).orElseThrow(()->new NotFoundException(ErrorCode.PASSPORT_NOT_FOUND,userId));
        return passportMapper.toResponse(passport);
    }
    @Transactional
    public void deletePassport(Long userId){
        User user=userRepository.findById(userId).orElseThrow(()->new NotFoundException(ErrorCode.STUDENT_NOT_FOUND,userId));
        if(user.getPassport()==null){
            throw  new NotFoundException(ErrorCode.PASSPORT_NOT_FOUND,userId);
        }
        user.setPassport(null);

    }

}