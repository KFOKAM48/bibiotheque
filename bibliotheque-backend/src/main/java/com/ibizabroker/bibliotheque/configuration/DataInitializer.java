package com.ibizabroker.bibliotheque.configuration;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsersRepository usersRepository;
    private final BooksRepository booksRepository;

    public DataInitializer(UsersRepository usersRepository, BooksRepository booksRepository) {
        this.usersRepository = usersRepository;
        this.booksRepository = booksRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (usersRepository.count() == 0) {
            Users u1 = new Users();
            u1.setUsername("adherent1");
            u1.setName("Adherent Un");
            u1.setPassword("pass1234");
            usersRepository.save(u1);

            Users u2 = new Users();
            u2.setUsername("adherent2");
            u2.setName("Adherent Deux");
            u2.setPassword("pass1234");
            usersRepository.save(u2);

            Users u3 = new Users();
            u3.setUsername("adherent3");
            u3.setName("Adherent Trois");
            u3.setPassword("pass1234");
            usersRepository.save(u3);

            Users u4 = new Users();
            u4.setUsername("adherent4");
            u4.setName("Adherent Quatre");
            u4.setPassword("pass1234");
            usersRepository.save(u4);

            Users u5 = new Users();
            u5.setUsername("adherent5");
            u5.setName("Adherent Cinq");
            u5.setPassword("pass1234");
            usersRepository.save(u5);

            Users u6 = new Users();
            u6.setUsername("adherent6");
            u6.setName("Adherent Six");
            u6.setPassword("pass1234");
            usersRepository.save(u6);

            Users u7 = new Users();
            u7.setUsername("adherent7");
            u7.setName("Adherent Sept");
            u7.setPassword("pass1234");
            usersRepository.save(u7);

            Users u8 = new Users();
            u8.setUsername("adherent8");
            u8.setName("Adherent Huit");
            u8.setPassword("pass1234");
            usersRepository.save(u8);

            Users u9 = new Users();
            u9.setUsername("adherent9");
            u9.setName("Adherent Neuf");
            u9.setPassword("pass1234");
            usersRepository.save(u9);

            Users u10 = new Users();
            u10.setUsername("adherent10");
            u10.setName("Adherent Dix");
            u10.setPassword("pass1234");
            usersRepository.save(u10);
        }

        if (booksRepository.count() == 0) {
            Books b1 = new Books();
            b1.setBookName("Livre A");
            b1.setBookAuthor("Auteur A");
            b1.setBookGenre("Roman");
            b1.setNoOfCopies(0);
            booksRepository.save(b1);

            Books b2 = new Books();
            b2.setBookName("Livre B");
            b2.setBookAuthor("Auteur B");
            b2.setBookGenre("Science-Fiction");
            b2.setNoOfCopies(0);
            booksRepository.save(b2);

            Books b3 = new Books();
            b3.setBookName("Livre C");
            b3.setBookAuthor("Auteur C");
            b3.setBookGenre("Histoire");
            b3.setNoOfCopies(2);
            booksRepository.save(b3);

            Books b4 = new Books();
            b4.setBookName("Livre D");
            b4.setBookAuthor("Auteur D");
            b4.setBookGenre("Philosophie");
            b4.setNoOfCopies(0);
            booksRepository.save(b4);

            Books b5 = new Books();
            b5.setBookName("Livre E");
            b5.setBookAuthor("Auteur E");
            b5.setBookGenre("Poésie");
            b5.setNoOfCopies(1);
            booksRepository.save(b5);

            Books b6 = new Books();
            b6.setBookName("Livre F");
            b6.setBookAuthor("Auteur F");
            b6.setBookGenre("Théâtre");
            b6.setNoOfCopies(0);
            booksRepository.save(b6);

            Books b7 = new Books();
            b7.setBookName("Livre G");
            b7.setBookAuthor("Auteur G");
            b7.setBookGenre("Essai");
            b7.setNoOfCopies(3);
            booksRepository.save(b7);

            Books b8 = new Books();
            b8.setBookName("Livre H");
            b8.setBookAuthor("Auteur H");
            b8.setBookGenre("Biographie");
            b8.setNoOfCopies(0);
            booksRepository.save(b8);

            Books b9 = new Books();
            b9.setBookName("Livre I");
            b9.setBookAuthor("Auteur I");
            b9.setBookGenre("Roman");
            b9.setNoOfCopies(1);
            booksRepository.save(b9);

            Books b10 = new Books();
            b10.setBookName("Livre J");
            b10.setBookAuthor("Auteur J");
            b10.setBookGenre("Science-Fiction");
            b10.setNoOfCopies(0);
            booksRepository.save(b10);

            Books b11 = new Books();
            b11.setBookName("Livre K");
            b11.setBookAuthor("Auteur K");
            b11.setBookGenre("Histoire");
            b11.setNoOfCopies(0);
            booksRepository.save(b11);

            Books b12 = new Books();
            b12.setBookName("Livre L");
            b12.setBookAuthor("Auteur L");
            b12.setBookGenre("Philosophie");
            b12.setNoOfCopies(2);
            booksRepository.save(b12);

            Books b13 = new Books();
            b13.setBookName("Livre M");
            b13.setBookAuthor("Auteur M");
            b13.setBookGenre("Poésie");
            b13.setNoOfCopies(0);
            booksRepository.save(b13);

            Books b14 = new Books();
            b14.setBookName("Livre N");
            b14.setBookAuthor("Auteur N");
            b14.setBookGenre("Théâtre");
            b14.setNoOfCopies(1);
            booksRepository.save(b14);

            Books b15 = new Books();
            b15.setBookName("Livre O");
            b15.setBookAuthor("Auteur O");
            b15.setBookGenre("Essai");
            b15.setNoOfCopies(0);
            booksRepository.save(b15);
        }
    }
}
