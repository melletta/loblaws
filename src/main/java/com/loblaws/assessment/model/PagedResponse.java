package com.loblaws.assessment.model;

import java.util.List;

/**
 * Paged envelope returned by the backend APIs. {@code data} holds either
 * {@link User} or {@link Article} entries depending on the endpoint.
 */
public class PagedResponse<T> {

    private int page;
    private int perPage;
    private int total;
    private int totalPages;
    private List<T> data;

    public PagedResponse() {
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPerPage() {
        return perPage;
    }

    public void setPerPage(int perPage) {
        this.perPage = perPage;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public List<T> getData() {
        return data;
    }

    public void setData(List<T> data) {
        this.data = data;
    }
}
