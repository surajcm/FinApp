package com.swingtrading.data.repository;

import com.swingtrading.core.models.Portfolio;

/**
 * Interface for portfolio persistence operations.
 */
public interface PortfolioRepository {

    /**
     * Saves the portfolio to persistent storage.
     */
    void save(Portfolio portfolio) throws Exception;

    /**
     * Loads the portfolio from persistent storage.
     */
    Portfolio load() throws Exception;

    /**
     * Checks if a saved portfolio exists.
     */
    boolean exists();

    /**
     * Deletes the saved portfolio.
     */
    void delete() throws Exception;
}
