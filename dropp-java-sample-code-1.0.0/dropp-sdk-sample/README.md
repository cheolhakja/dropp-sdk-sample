# Sample Code for using Dropp Java SDK

## Overview
This sample code showcases the use of Dropp Java SDK. 
This is a Spring Boot application that you should be able to run it locally. 
See 'How to run' below for details.
 
**NOTE**: We strongly encourage creating your own. This code is provided as-is and is not battle tested. We provide this for your reference only.

The `CallbackController` class is a good place to start looking into the code.

## Dropp Concepts
Refer to our merchant guide, available in Merchant Portal, to learn more about Dropp and the concepts.


## How to run the sample code
See below for necessary configurations. Once you have set them up, you can run the app like any other
Spring Boot application.


## Configurations
### Environment
Dropp SDK provides us 2 environments - `SANDBOX` and `PROD`. Test your code against the `SANDBOX` environment
before going live. Use `PROD` environment for your live code.
In this sample, you can specify the environment in application.properties
```
dropp.environment=SANDBOX
```

### Sample Data
This app is set up to run based off of sample data provided in `resources\merchant-sample-data.txt` file.
Dummy data is included in the file. Replace it with your merchant id and private key.
NOTE: Do not check in the files with your private key into your repository. Keep your private key secure.

### Working File
The sample code create a file named dropp_rps_token.txt to save the authorization token for recurring payments.
In a production system, you'd save it to your database. Feel free to delete this file or clean up as needed.

## Change Log

Version 1.0: 
    Samples for single payment as well as recurring payments, using Dropp SDK 1.0
