package com.example.lr7.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "books")
@PrimaryKeyJoinColumn(name = "edition_id")
public class Book extends Edition {
    @Column(nullable = false, length = 255)
    private String author;

    public Book() {
    }

    public Book(String title, int year, String author) {
        super(title, year);
        this.author = author;
    }

    public Book(String title, int year, String author, Publisher publisher) {
        this(title, year, author);
        setPublisher(publisher);
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    @Override
    public String toString() {
        return "Book{" +
                "id=" + getId() +
                ", title='" + getTitle() + '\'' +
                ", year=" + getYear() +
                ", author='" + author + '\'' +
                '}';
    }
}
