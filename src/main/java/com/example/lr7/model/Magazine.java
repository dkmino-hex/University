package com.example.lr7.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "magazines")
@PrimaryKeyJoinColumn(name = "edition_id")
public class Magazine extends Edition {
    @Column(name = "issue_number", nullable = false)
    private int issueNumber;

    public Magazine() {
    }

    public Magazine(String title, int year, int issueNumber) {
        super(title, year);
        this.issueNumber = issueNumber;
    }

    public Magazine(String title, int year, int issueNumber, Publisher publisher) {
        this(title, year, issueNumber);
        setPublisher(publisher);
    }

    public int getIssueNumber() {
        return issueNumber;
    }

    public void setIssueNumber(int issueNumber) {
        this.issueNumber = issueNumber;
    }

    @Override
    public String toString() {
        return "Magazine{" +
                "id=" + getId() +
                ", title='" + getTitle() + '\'' +
                ", year=" + getYear() +
                ", issueNumber=" + issueNumber +
                '}';
    }
}
