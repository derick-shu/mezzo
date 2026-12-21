package com.cofedream.aimusicbeat.core.repository;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.io.Serializable;

/**
 * Base repository
 * @date 2022-11-28
 */
@NoRepositoryBean
public interface BaseRepository<T,ID> extends ListCrudRepository<T, ID>, PagingAndSortingRepository<T, ID> {

}
