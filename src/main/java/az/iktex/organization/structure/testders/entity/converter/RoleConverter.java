package az.iktex.organization.structure.testders.entity.converter;

import az.iktex.organization.structure.testders.enums.Role;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class RoleConverter implements AttributeConverter<Role, Integer> {

    @Override
    public Integer convertToDatabaseColumn(Role role) {
        if (role==null){
            return null;
        }
        return role.getDbCode();
    }
    @Override
    public Role convertToEntityAttribute(Integer dbCode) {
        if (dbCode==null){
            return null;
        }
        return Role.findByDbCode(dbCode);

    }
}
