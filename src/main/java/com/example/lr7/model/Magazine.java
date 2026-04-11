package com.example.lr7.model;

public class Magazine extends Edition {
    private int issueNumber;

    public Magazine() {
    }

    public Magazine(String title, int year, int issueNumber) {
        super(title, year);
        this.issueNumber = issueNumber;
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
