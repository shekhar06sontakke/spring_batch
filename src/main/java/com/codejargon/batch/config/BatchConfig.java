package com.codejargon.batch.config;

import com.codejargon.batch.model.AccountEntity;
import com.codejargon.batch.model.PersonEntity;
import com.codejargon.batch.model.TransactionEntity;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.batch.core.*;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.listener.JobExecutionListenerSupport;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.batch.item.file.*;
import org.springframework.batch.item.file.mapping.*;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.batch.JobLauncherApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
//import org.springframework.context.annotationConfiguration;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.transaction.PlatformTransactionManager;

import java.beans.PropertyEditor;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;


//import com.example.batch.entity.AccountEntity;
//import com.example.batch.entity.TransactionEntity;

@Configuration
public class BatchConfig {

    @Value("${input.base-path}")
    private String inputBasePath;


    /* =========================================================
       PERSON READER
       ========================================================= */
    @Bean
    public MultiResourceItemReader<PersonEntity> personMultiReader() throws Exception {
        MultiResourceItemReader<PersonEntity> reader = new MultiResourceItemReader<>();
        reader.setResources(
                new PathMatchingResourcePatternResolver()
                        .getResources(inputBasePath + "person*.dat")
        );
        reader.setDelegate(personReader());
        return reader;
    }

    @Bean
    public FlatFileItemReader<PersonEntity> personReader() {
        FlatFileItemReader<PersonEntity> reader = new FlatFileItemReader<>();
        reader.setLinesToSkip(2);

        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer("|");
        tokenizer.setNames("id", "name", "age", "city");

        BeanWrapperFieldSetMapper<PersonEntity> mapper =
                new BeanWrapperFieldSetMapper<>();
        mapper.setTargetType(PersonEntity.class);

        DefaultLineMapper<PersonEntity> lineMapper = new DefaultLineMapper<>();
        lineMapper.setLineTokenizer(tokenizer);
        lineMapper.setFieldSetMapper(mapper);

        reader.setLineMapper(lineMapper);
        return reader;
    }

    /* =========================================================
       ACCOUNT READER
       ========================================================= */
    @Bean
    public MultiResourceItemReader<AccountEntity> accountMultiReader() throws Exception {
        MultiResourceItemReader<AccountEntity> reader = new MultiResourceItemReader<>();
        reader.setResources(
                new PathMatchingResourcePatternResolver()
                        .getResources(inputBasePath +"account*.dat")
        );
        reader.setDelegate(accountReader());
        return reader;
    }

    @Bean
    public FlatFileItemReader<AccountEntity> accountReader() {
        FlatFileItemReader<AccountEntity> reader = new FlatFileItemReader<>();
        reader.setLinesToSkip(2);

        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer("|");
        tokenizer.setNames("accountNo", "accountType", "balance");

        BeanWrapperFieldSetMapper<AccountEntity> mapper =
                new BeanWrapperFieldSetMapper<>();
        mapper.setTargetType(AccountEntity.class);

        DefaultLineMapper<AccountEntity> lineMapper = new DefaultLineMapper<>();
        lineMapper.setLineTokenizer(tokenizer);
        lineMapper.setFieldSetMapper(mapper);

        reader.setLineMapper(lineMapper);
        return reader;
    }

    /* =========================================================
       TRANSACTION READER
       ========================================================= */
    @Bean
    public MultiResourceItemReader<TransactionEntity> transactionMultiReader(
            FlatFileItemReader<TransactionEntity> transactionReader) throws Exception {

        MultiResourceItemReader<TransactionEntity> reader =
                new MultiResourceItemReader<>();

        reader.setResources(
                new PathMatchingResourcePatternResolver()
                        .getResources(inputBasePath + "TRANSACTION*.dat")
        );

        reader.setDelegate(transactionReader);
        return reader;
    }



    @Bean
    public ConversionService batchConversionService() {
        DefaultConversionService conversionService =
                new DefaultConversionService();

        // String -> LocalDate (ISO format: yyyy-MM-dd)
        conversionService.addConverter(String.class, LocalDate.class,
                source -> LocalDate.parse(source));

        return conversionService;
    }



    @Bean
    public FlatFileItemReader<TransactionEntity> transactionReader(
            ConversionService batchConversionService) {

        FlatFileItemReader<TransactionEntity> reader =
                new FlatFileItemReader<>();
        reader.setLinesToSkip(2);

        DelimitedLineTokenizer tokenizer =
                new DelimitedLineTokenizer("|");
        tokenizer.setNames("txnId", "accountNo", "amount", "txnDate");

        BeanWrapperFieldSetMapper<TransactionEntity> mapper =
                new BeanWrapperFieldSetMapper<>();
        mapper.setTargetType(TransactionEntity.class);
        mapper.setConversionService(batchConversionService); // ⭐ KEY LINE

        DefaultLineMapper<TransactionEntity> lineMapper =
                new DefaultLineMapper<>();
        lineMapper.setLineTokenizer(tokenizer);
        lineMapper.setFieldSetMapper(mapper);

        reader.setLineMapper(lineMapper);
        return reader;
    }



    /* =========================================================
       WRITER
       ========================================================= */
    @Bean
    public JpaItemWriter<Object> writer(EntityManagerFactory emf) {
        JpaItemWriter<Object> writer = new JpaItemWriter<>();
        writer.setEntityManagerFactory(emf);
        return writer;
    }

    /* =========================================================
       STEPS
       ========================================================= */
    @Bean
    public Step personStep(JobRepository jobRepository,
                           PlatformTransactionManager transactionManager,
                           EntityManagerFactory emf) throws Exception {

        return new StepBuilder("person-step", jobRepository)
                .<PersonEntity, PersonEntity>chunk(50, transactionManager)
                .reader(personMultiReader())
                .writer(writer(emf))
                .build();
    }

    @Bean
    public Step accountStep(JobRepository jobRepository,
                            PlatformTransactionManager transactionManager,
                            EntityManagerFactory emf) throws Exception {

        return new StepBuilder("account-step", jobRepository)
                .<AccountEntity, AccountEntity>chunk(50, transactionManager)
                .reader(accountMultiReader())
                .writer(writer(emf))
                .build();
    }

    @Bean
    public Step transactionStep(JobRepository jobRepository,
                                PlatformTransactionManager transactionManager,
                                EntityManagerFactory emf,
                                MultiResourceItemReader<TransactionEntity> transactionMultiReader) {

        return new StepBuilder("transaction-step", jobRepository)
                .<TransactionEntity, TransactionEntity>chunk(50, transactionManager)
                .reader(transactionMultiReader)     // ✅ injected bean
                .writer(writer(emf))
                .build();
    }


    /* =========================================================
       JOB
       ========================================================= */
    @Bean
    public Job multiFeedJob(JobRepository jobRepository,
                            Step personStep,
                            Step accountStep,
                            Step transactionStep) {

        return new JobBuilder("multi-feed-job", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(personStep)
                .next(accountStep)
                .next(transactionStep)
                .build();
    }

//    @Bean
//    public JobExecutionListener jobListener() {
//        return new JobExecutionListenerSupport() {
//            @Override
//            public void afterJob(JobExecution jobExecution) {
//                if (jobExecution.getStatus() == BatchStatus.FAILED) {
//                    System.exit(1);
//                }
//                System.exit(0);
//            }
//        };
//    }


//    @Bean
//    public JobLauncherApplicationRunner jobLauncherApplicationRunner(
//            JobLauncher jobLauncher,
//            JobExplorer jobExplorer,
//            JobRepository jobRepository) {
//
//        JobLauncherApplicationRunner runner =
//                new JobLauncherApplicationRunner(jobLauncher, jobExplorer, jobRepository);
//
//        // IMPORTANT: allows spring.batch.job.name to work
//        //runner.setJobName("${spring.batch.job.name}");
//
//        return runner;
//    }

}

