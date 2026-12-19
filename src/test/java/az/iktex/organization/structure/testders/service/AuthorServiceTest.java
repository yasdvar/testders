package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.entity.Book;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.AuthorMapper;
import az.iktex.organization.structure.testders.mapper.BookMapper;
import az.iktex.organization.structure.testders.repository.AuthorRepository;
import az.iktex.organization.structure.testders.repository.BookRepository;
import az.iktex.organization.structure.testders.request.AuthorRequest;
import az.iktex.organization.structure.testders.response.AuthorResponse;
import az.iktex.organization.structure.testders.response.BookResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private AuthorMapper authorMapper;
    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private AuthorService authorService;

    private final AuthorRequest request = new AuthorRequest("Nizami", "Ganjavi", "Azerbaijan");
    private final AuthorResponse response = new AuthorResponse(1L, "Nizami", "Ganjavi", "Azerbaijan");

    @Test
    void createSavesAuthorWhenUnique() {
        Author author = new Author();
        when(authorRepository.existsByNameAndSurname("Nizami", "Ganjavi")).thenReturn(false);
        when(authorMapper.toEntity(request)).thenReturn(author);
        when(authorRepository.save(author)).thenReturn(author);
        when(authorMapper.toResponse(author)).thenReturn(response);

        assertEquals(response, authorService.create(request));
    }

    @Test
    void createThrowsWhenAuthorAlreadyExists() {
        when(authorRepository.existsByNameAndSurname("Nizami", "Ganjavi")).thenReturn(true);
        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class, () -> authorService.create(request));
        assertEquals(ErrorCode.AUTHOR_ALREADY_EXISTS, ex.getErrorCode());
    }

    @Test
    void getByIdReturnsResponseOrThrowsNotFound() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorMapper.toResponse(author)).thenReturn(response);
        assertEquals(response, authorService.getById(1L));

        when(authorRepository.findById(99L)).thenReturn(Optional.empty());
        NotFoundException ex = assertThrows(NotFoundException.class, () -> authorService.getById(99L));
        assertEquals(ErrorCode.AUTHOR_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getAllHandlesNullBlankAndCountryFilter() {
        List<Author> authors = List.of(new Author());
        List<AuthorResponse> responses = List.of(response);
        when(authorRepository.findAll()).thenReturn(authors);
        when(authorRepository.findAllByCountry("Azerbaijan")).thenReturn(authors);
        when(authorMapper.toResponseList(authors)).thenReturn(responses);

        assertEquals(responses, authorService.getAll(null));
        assertEquals(responses, authorService.getAll("   "));
        assertEquals(responses, authorService.getAll("Azerbaijan"));
    }

    @Test
    void getWithoutBooksReturnsMappedList() {
        List<Author> authors = List.of(new Author());
        when(authorRepository.findAllWithoutBooks()).thenReturn(authors);
        when(authorMapper.toResponseList(authors)).thenReturn(List.of(response));

        assertEquals(List.of(response), authorService.getWithoutBooks());
    }

    @Test
    void getBooksReturnsListOrThrowsWhenAuthorMissing() {
        Author author = new Author();
        List<Book> books = List.of(new Book());
        List<BookResponse> bookResponses = List.of(new BookResponse(1L, "Khamsa", BigDecimal.TEN, 300, List.of()));
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(bookRepository.findAllByAuthorId(1L)).thenReturn(books);
        when(bookMapper.toResponseList(books)).thenReturn(bookResponses);
        assertEquals(bookResponses, authorService.getBooks(1L));

        when(authorRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> authorService.getBooks(99L));
    }

    @Test
    void updateSucceedsOrThrowsAlreadyExistsOrNotFound() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorRepository.existsByNameAndSurnameAndIdNot("Nizami", "Ganjavi", 1L)).thenReturn(false);
        when(authorMapper.toResponse(author)).thenReturn(response);

        assertEquals(response, authorService.update(1L, request));
        verify(authorMapper).updateEntity(request, author);

        when(authorRepository.existsByNameAndSurnameAndIdNot("Nizami", "Ganjavi", 1L)).thenReturn(true);
        assertThrows(AlreadyExistsException.class, () -> authorService.update(1L, request));

        when(authorRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> authorService.update(99L, request));
    }

    @Test
    void deleteRemovesAuthorOrThrowsNotFound() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        authorService.delete(1L);
        verify(authorRepository).delete(author);

        when(authorRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> authorService.delete(99L));
    }
}
