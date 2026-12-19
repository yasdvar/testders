package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.entity.AuthorBook;
import az.iktex.organization.structure.testders.entity.Book;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.BookMapper;
import az.iktex.organization.structure.testders.repository.AuthorBookRepository;
import az.iktex.organization.structure.testders.repository.AuthorRepository;
import az.iktex.organization.structure.testders.repository.BookRepository;
import az.iktex.organization.structure.testders.request.BookRequest;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private AuthorBookRepository authorBookRepository;
    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private BookService bookService;

    private final BookRequest request = new BookRequest("Clean Code", BigDecimal.valueOf(35), 464);
    private final BookResponse response = new BookResponse(1L, "Clean Code", BigDecimal.valueOf(35), 464, List.of());

    @Test
    void createSavesOrThrowsAlreadyExists() {
        Book book = new Book();
        when(bookRepository.existsByTitle("Clean Code")).thenReturn(false);
        when(bookMapper.toEntity(request)).thenReturn(book);
        when(bookRepository.save(book)).thenReturn(book);
        when(bookMapper.toResponse(book)).thenReturn(response);
        assertEquals(response, bookService.create(request));

        when(bookRepository.existsByTitle("Clean Code")).thenReturn(true);
        assertEquals(ErrorCode.BOOK_ALREADY_EXISTS,
                assertThrows(AlreadyExistsException.class, () -> bookService.create(request)).getErrorCode());
    }

    @Test
    void getByIdReturnsDetailOrThrowsNotFound() {
        Book book = new Book();
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));
        when(bookMapper.toDetailResponse(book)).thenReturn(response);
        assertEquals(response, bookService.getById(1L));

        when(bookRepository.findByIdWithAuthors(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.BOOK_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> bookService.getById(99L)).getErrorCode());
    }

    @Test
    void getAllHandlesNullBlankAndTitleSearch() {
        List<Book> books = List.of(new Book());
        when(bookRepository.findAll()).thenReturn(books);
        when(bookRepository.findAllByTitleContainingIgnoreCase("clean")).thenReturn(books);
        when(bookMapper.toResponseList(books)).thenReturn(List.of(response));

        assertEquals(List.of(response), bookService.getAll(null));
        assertEquals(List.of(response), bookService.getAll("  "));
        assertEquals(List.of(response), bookService.getAll("clean"));
    }

    @Test
    void getCheaperThanReturnsMappedList() {
        List<Book> books = List.of(new Book());
        when(bookRepository.findAllByPriceLessThanEqualOrderByPriceAsc(BigDecimal.TEN)).thenReturn(books);
        when(bookMapper.toResponseList(books)).thenReturn(List.of(response));
        assertEquals(List.of(response), bookService.getCheaperThan(BigDecimal.TEN));
    }

    @Test
    void updateCoversSuccessDuplicateAndNotFound() {
        Book book = new Book();
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookRepository.existsByTitleAndIdNot("Clean Code", 1L)).thenReturn(false);
        when(bookMapper.toResponse(book)).thenReturn(response);
        assertEquals(response, bookService.update(1L, request));
        verify(bookMapper).updateEntity(request, book);

        when(bookRepository.existsByTitleAndIdNot("Clean Code", 1L)).thenReturn(true);
        assertThrows(AlreadyExistsException.class, () -> bookService.update(1L, request));

        when(bookRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> bookService.update(99L, request));
    }

    @Test
    void deleteRemovesBookOrThrowsNotFound() {
        Book book = new Book();
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        bookService.delete(1L);
        verify(bookRepository).delete(book);

        when(bookRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> bookService.delete(99L));
    }

    @Test
    void addAuthorCoversAllBranches() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.BOOK_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> bookService.addAuthor(99L, 1L)).getErrorCode());

        Book book = new Book();
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(authorRepository.findById(99L)).thenReturn(Optional.empty());
        assertEquals(ErrorCode.AUTHOR_NOT_FOUND,
                assertThrows(NotFoundException.class, () -> bookService.addAuthor(1L, 99L)).getErrorCode());

        Author author = new Author();
        when(authorRepository.findById(2L)).thenReturn(Optional.of(author));
        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(true);
        assertEquals(ErrorCode.BOOK_AUTHOR_ALREADY_LINKED,
                assertThrows(AlreadyExistsException.class, () -> bookService.addAuthor(1L, 2L)).getErrorCode());

        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(false);
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));
        when(bookMapper.toDetailResponse(book)).thenReturn(response);
        assertEquals(response, bookService.addAuthor(1L, 2L));
        verify(authorBookRepository).save(any(AuthorBook.class));
    }

    @Test
    void removeAuthorSucceedsOrThrowsNotFound() {
        when(authorBookRepository.deleteByAuthorIdAndBookId(2L, 1L)).thenReturn(0);
        assertEquals(ErrorCode.BOOK_AUTHOR_NOT_LINKED,
                assertThrows(NotFoundException.class, () -> bookService.removeAuthor(1L, 2L)).getErrorCode());

        when(authorBookRepository.deleteByAuthorIdAndBookId(2L, 1L)).thenReturn(1);
        bookService.removeAuthor(1L, 2L);
    }
}
