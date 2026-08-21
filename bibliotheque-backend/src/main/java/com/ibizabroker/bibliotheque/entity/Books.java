package com.ibizabroker.bibliotheque.entity;

import javax.persistence.*;

@Entity
@Table(name = "Books")
public class Books {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Integer bookId;
    private String bookName;
    private String bookAuthor;
    private String bookGenre;
    private Integer noOfCopies;

    // Getters et Setters
    public Integer getBookId() { return bookId; }
    public void setBookId(Integer bookId) { this.bookId = bookId; }

    public String getBookName() { return bookName; }
    public void setBookName(String bookName) { this.bookName = bookName; }

    public String getBookAuthor() { return bookAuthor; }
    public void setBookAuthor(String bookAuthor) { this.bookAuthor = bookAuthor; }

    public String getBookGenre() { return bookGenre; }
    public void setBookGenre(String bookGenre) { this.bookGenre = bookGenre; }

    public Integer getNoOfCopies() { return noOfCopies; }
    public void setNoOfCopies(Integer noOfCopies) { this.noOfCopies = noOfCopies; }

    public void borrowBook() { this.noOfCopies--; }
    public void returnBook() { this.noOfCopies++; }
}