package az.iktex.organization.structure.testders.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import org.hibernate.annotations.Check;


import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "courses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Check(name = "chk_course_capacity",constraints = "capacity>0")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE,region = "courses")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name ="title",nullable = false,unique = true,length = 100)
    private String title;

    @Column(name = "credit",nullable = false)
    private Integer credit;

    @Column(name = "teacher",nullable = false,length = 50)
    private String teacher;

    //bir telebe bir nece kurs yazila biler yeni eger kurs silinende telebede silinseydi
    //o telebenin basqa kurslardanda silinmesi hali arzuolunan deyil

    @ManyToMany(mappedBy ="courses",fetch = FetchType.LAZY)
    private Set<Student> students=new HashSet<>();

    @Column(name="capacity",nullable = false)
    private Integer capacity=30;
}
